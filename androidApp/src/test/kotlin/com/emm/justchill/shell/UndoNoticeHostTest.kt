package com.emm.justchill.shell

import android.app.Application
import android.os.Looper
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.account.CreateAccountUseCase
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.DeleteUserAccountUseCase
import com.emm.justchill.core.domain.auth.SignOutUseCase
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupEraser
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.platform.DeviceTimeSource
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.feature.loan.LoansRoute
import com.emm.justchill.feature.transaction.AddTransactionRoute
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import androidx.compose.ui.platform.AccessibilityManager as ComposeAccessibilityManager

private const val SAVED: String = "Guardaste S/ 18.00 en Comida"
private const val UNDO: String = "Deshacer"
private const val FAILED_WITH_ITS_BUTTON: String = "No se pudo deshacer. Prueba otra vez"
private const val FAILED_WITHOUT_ONE: String = "No se pudo deshacer"
private const val UNREACHABLE: String = "Sin conexión — revisa tu internet"
private const val PAD_WITHOUT_ACCOUNTS: String = "Crea una cuenta primero"
private const val LONGER_THAN_A_MESSAGE_MILLIS: Long = 11_000L

@RunWith(RobolectricTestRunner::class)
class UndoNoticeHostTest {

    private val backupRepository = FakeBackupRepository()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            single<TimeSource> { DeviceTimeSource }
            factory<BackupRepository> { backupRepository }
            factory<AuthRepository> { SignedInAuthRepository() }
            single<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
            factory<BackupEraser> { NothingToErase() }
        },
    )

    @get:Rule(order = 1)
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private var undone: Int = 0

    @Test
    fun `the pad that asks again opens after Deshacer`() {
        openApp()
        send(pageAfterUndo = AddTransactionRoute())
        composeRule.onNodeWithText(SAVED).assertIsDisplayed()

        composeRule.onNodeWithText(UNDO).performClick()

        composeRule.waitUntilDrawn(hasText(PAD_WITHOUT_ACCOUNTS))
        assertEquals(1, undone)
        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
    }

    @Test
    fun `the notice ends by itself after 10 seconds`() {
        openApp()
        send()
        passSeconds(9)
        composeRule.onNodeWithText(SAVED).assertIsDisplayed()

        passSeconds(1)

        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
    }

    @Test
    fun `the notice lasts what the accessibility setting recommends`() {
        val asksForMore: ComposeAccessibilityManager = ThirtySecondsForControls()
        openApp(asksForMore)
        send()
        passSeconds(29)
        composeRule.onNodeWithText(SAVED).assertIsDisplayed()

        passSeconds(1)

        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
    }

    @Test
    fun `the notice stays with TalkBack on until it is dismissed`() {
        setTalkBack(isOn = true)
        openApp()
        send()
        passSeconds(600)
        composeRule.onNodeWithText(SAVED).assertIsDisplayed()

        val dismiss: CustomAccessibilityAction = composeRule.onNodeWithText(SAVED).fetchSemanticsNode()
            .config[SemanticsActions.CustomActions].single()
        assertEquals("Descartar", dismiss.label)
        composeRule.runOnUiThread { assertTrue(dismiss.action()) }

        composeRule.waitForIdle()
        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
        assertEquals(0, undone)
    }

    @Test
    fun `turning TalkBack on stops the clock of the notice that is up`() {
        openApp()
        send()
        passSeconds(9)

        setTalkBack(isOn = true)
        composeRule.waitForIdle()
        passSeconds(600)

        composeRule.onNodeWithText(SAVED).assertIsDisplayed()
    }

    @Test
    fun `TalkBack reads the notice when it can, without the focus moving to it`() {
        openApp()

        send()

        composeRule.onNodeWithText(SAVED)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        composeRule.onNode(isFocused()).assertDoesNotExist()
    }

    @Test
    fun `the notice outlives a change of tab`() {
        openApp()
        send()

        composeRule.tab("Cuentas").performClick()

        composeRule.onNodeWithText(SAVED).assertIsDisplayed()
    }

    @Test
    fun `the notice outlives a page that opens over it`() {
        openApp()
        composeRule.tab("Más, requiere tu atención").performClick()
        send()

        composeRule.waitUntilMoreStopsMoving()
        composeRule.onNodeWithText("Categorías").performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Nueva categoría"))

        composeRule.onNodeWithText(SAVED).assertIsDisplayed()
    }

    @Test
    fun `the pad ends the notice when it opens`() {
        openApp()
        send()
        composeRule.onNodeWithText(SAVED).assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.waitUntilDrawn(hasText(PAD_WITHOUT_ACCOUNTS))
        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
    }

    @Test
    fun `a write to the ledger ends the notice`() {
        openApp()
        send()
        composeRule.onNodeWithText(SAVED).assertIsDisplayed()

        runBlocking { host.get<CreateAccountUseCase>()("Yape", AccountType.Wallet) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
    }

    @Test
    fun `the notice outlives signing out`() {
        openApp()
        send()

        runBlocking { host.get<SignOutUseCase>()() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(SAVED).assertIsDisplayed()
    }

    @Test
    fun `the notice outlives deleting the identity`() {
        openApp()
        send()

        runBlocking { host.get<DeleteUserAccountUseCase>()() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(SAVED).assertIsDisplayed()
    }

    @Test
    fun `the time of the notice runs while the app is in the background`() {
        openApp()
        send()
        composeRule.onNodeWithText(SAVED).assertIsDisplayed()

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        passSeconds(10)
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
    }

    @Test
    fun `a running undo is finished even when the activity that sent it is recreated`() {
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        openApp()
        send(pageAfterUndo = AddTransactionRoute()) { hold.await() }
        composeRule.onNodeWithText(UNDO).performClick()

        recreate()
        composeRule.onNodeWithText(SAVED).assertIsDisplayed()
        hold.complete(Unit)

        composeRule.waitUntilDrawn(hasText(PAD_WITHOUT_ACCOUNTS))
        assertEquals(1, undone)
    }

    @Test
    fun `the notice keeps the time it had left when the activity is recreated`() {
        openApp()
        send()
        passSeconds(6)

        recreate()
        composeRule.onNodeWithText(SAVED).assertIsDisplayed()
        passSeconds(4)

        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
    }

    @Test
    fun `a failed undo is said in the notice, which keeps its button`() {
        openApp()
        send { error("the ledger is locked") }

        composeRule.onNodeWithText(UNDO).performClick()

        composeRule.onNodeWithText(FAILED_WITH_ITS_BUTTON).assertIsDisplayed()
        composeRule.onNodeWithText(UNDO).assertIsDisplayed()
    }

    @Test
    fun `a failed undo is said after the pad that ended its notice closes`() {
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        openApp()
        send { hold.await() }
        composeRule.onNodeWithText(UNDO).performClick()
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.waitUntilDrawn(hasText(PAD_WITHOUT_ACCOUNTS))

        hold.completeExceptionally(IllegalStateException("the ledger is locked"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText(FAILED_WITHOUT_ONE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.onNodeWithText(FAILED_WITHOUT_ONE).assertIsDisplayed()
    }

    @Test
    fun `a message is drawn above the notice, which stays where it was`() {
        openApp()
        composeRule.tab("Más, requiere tu atención").performClick()
        composeRule.waitUntilMoreStopsMoving()
        send()
        val alone: DpRect = composeRule.onNodeWithText(SAVED).getUnclippedBoundsInRoot()

        composeRule.askForAFullBackup()
        backupRepository.failExport(DomainException.NetworkUnavailable(IllegalStateException("offline")))
        composeRule.waitUntilDrawn(hasText(UNREACHABLE))

        val message: DpRect = composeRule.onNodeWithText(UNREACHABLE).getUnclippedBoundsInRoot()
        assertTrue(message.bottom < alone.top, "$message is not above $alone")
        assertEquals(alone, composeRule.onNodeWithText(SAVED).getUnclippedBoundsInRoot())
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_MESSAGE_MILLIS)
        composeRule.onNodeWithText(UNREACHABLE).assertDoesNotExist()
        assertEquals(alone, composeRule.onNodeWithText(SAVED).getUnclippedBoundsInRoot())
    }

    @Test
    fun `the notice sits 12dp above the bar`() {
        openApp()
        send()

        val notice: DpRect = composeRule.onNodeWithText(SAVED).getUnclippedBoundsInRoot()
        val bar: DpRect = composeRule.tab("Cuentas").getUnclippedBoundsInRoot()

        assertTrue(notice.height >= 56.dp)
        assertEquals(12f, (bar.top - notice.bottom).value, absoluteTolerance = 1f)
    }

    private fun send(pageAfterUndo: AddTransactionRoute? = null, work: suspend () -> Unit = {}) {
        val notice = UndoNotice(SAVED, pageAfterUndo) {
            undone++
            work()
        }
        composeRule.runOnUiThread { host.get<UndoNoticeLife>().show(notice, sentFrom = LoansRoute) }
        composeRule.waitForIdle()
    }

    private fun passSeconds(seconds: Long) {
        composeRule.runOnUiThread { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds)) }
        composeRule.waitForIdle()
    }

    private fun setTalkBack(isOn: Boolean) {
        val application: Application = ApplicationProvider.getApplicationContext()
        shadowOf(application.getSystemService(AccessibilityManager::class.java)).setTouchExplorationEnabled(isOn)
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        openApp()
        composeRule.waitForIdle()
    }

    private fun openApp(accessibility: ComposeAccessibilityManager? = null) {
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                CompositionLocalProvider(
                    LocalAccessibilityManager provides (accessibility ?: LocalAccessibilityManager.current),
                ) {
                    KoinIsolatedContext(host.app) { AppNavHost() }
                }
            }
        }
    }
}

private class ThirtySecondsForControls : ComposeAccessibilityManager {
    override fun calculateRecommendedTimeoutMillis(
        originalTimeoutMillis: Long,
        containsIcons: Boolean,
        containsText: Boolean,
        containsControls: Boolean,
    ): Long = if (containsControls) 30_000L else originalTimeoutMillis
}

private class NothingToErase : BackupEraser {
    override suspend fun eraseOwnedBackups(userId: String) = Unit
}

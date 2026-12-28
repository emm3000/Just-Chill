package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupEraser
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeBackupAvailability
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val MORE_WITH_A_PENDING_DISCLOSURE: String = "Más, requiere tu atención"
private const val NOT_DELETED: String =
    "No pudimos borrar tus respaldos en la nube. Tu cuenta NO fue eliminada"
private const val LONGER_THAN_A_MESSAGE_MILLIS: Long = 11_000L

private class HeldBackupEraser : BackupEraser {

    private val outcome: CompletableDeferred<Unit> = CompletableDeferred()

    fun fail() {
        outcome.completeExceptionally(DomainException.BackupsNotErased(failedCount = 1))
    }

    override suspend fun eraseOwnedBackups(userId: String): Unit = outcome.await()
}

@RunWith(RobolectricTestRunner::class)
class AccountDeletionWhileHiddenTest {

    private val eraser = HeldBackupEraser()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<AuthRepository> { SignedInAuthRepository() }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
            factory<BackupEraser> { eraser }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `an account that could not be deleted while its tab was hidden is reported once, on return`() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.tab(MORE_WITH_A_PENDING_DISCLOSURE).performClick()
        composeRule.waitUntilMoreStopsMoving()
        composeRule.onNodeWithText("ana@example.com").performScrollTo().performClick()
        composeRule.tapOnceDrawn(hasText("Eliminar cuenta"))
        composeRule.waitUntilDrawn(hasText("¿Eliminar tu cuenta?"))
        composeRule.tapOnceDrawn(hasText("Eliminar cuenta"))
        composeRule.tab("Cuentas").performClick()
        composeRule.waitForIdle()

        eraser.fail()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(NOT_DELETED).assertDoesNotExist()

        composeRule.tab(MORE_WITH_A_PENDING_DISCLOSURE).performClick()
        composeRule.onNodeWithText(NOT_DELETED).assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_MESSAGE_MILLIS)
        composeRule.tab("Cuentas").performClick()
        composeRule.tab(MORE_WITH_A_PENDING_DISCLOSURE).performClick()

        composeRule.onNodeWithText(NOT_DELETED).assertDoesNotExist()
    }
}

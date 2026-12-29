package com.emm.justchill.shell

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.russhwolf.settings.Settings
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val FIRST_SPEND: String = "Anotar mi primer gasto"
private const val HAS_A_COPY: String = "Ya tengo una copia"
private const val QUESTION: String = "¿Reemplazar todo lo de este teléfono?"
private const val LANDED: String = "Volvió tu copia del 12 de agosto de 2025, con 1 movimiento y 2 deudas"

@RunWith(RobolectricTestRunner::class)
class FirstUseTest {

    private val documentPicker = DocumentPicker()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = false) }
            single { LedgerSeeds(listOf(LedgerSeed(accounts = emptySet(), categories = emptySet()))) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val fromAFile: SemanticsMatcher = hasText("Desde un archivo") and hasClickAction()

    private lateinit var appLifecycle: LifecycleRegistry

    private val appOwner: LifecycleOwner = object : LifecycleOwner {
        override val lifecycle: Lifecycle
            get() = appLifecycle
    }

    @Before
    fun forgetEveryPreference() {
        host.get<AppPreferences>().firstLaunchSeen = false
        host.get<Settings>().clear()
    }

    @Test
    fun `a phone with the key it holds today opens on its movements`() {
        host.get<Settings>().putBoolean("first_launch_seen", true)

        openApp()

        composeRule.tab("Inicio").assertIsSelected()
        composeRule.onNodeWithText(FIRST_SPEND).assertDoesNotExist()
    }

    @Test
    fun `a phone that never opened the app opens on the welcome page`() {
        openApp()

        composeRule.onNodeWithText(FIRST_SPEND).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Anotar movimiento").assertDoesNotExist()
    }

    @Test
    fun `closing the first pad lands on the movements`() {
        openApp()

        composeRule.onNodeWithText(FIRST_SPEND).performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Cerrar"))
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.tab("Inicio").assertIsSelected()
        assertTrue(isWelcomePageSeen())
    }

    @Test
    fun `a copy brought from the welcome page lands on the movements`() {
        openApp()

        pick(copyFile("snapshot-v6.json"))

        composeRule.waitUntilDrawn(hasText(LANDED))
        composeRule.tab("Inicio").assertIsSelected()
        assertEquals(listOf("tx-1"), movements())
        assertTrue(isWelcomePageSeen())
    }

    @Test
    fun `a copy that lands with the app in the background is on the movements on the way back`() {
        openApp()
        val document = HeldDocument(id = "msf:1", json = copyFile("snapshot-v6.json"))
        openThePicker()
        composeRule.runOnUiThread {
            appLifecycle.currentState = Lifecycle.State.CREATED
            documentPicker.pick(document)
        }
        composeRule.finishReading(document)
        composeRule.waitUntil(HOST_WAIT_MILLIS) {
            composeRule.waitForIdle()
            isWelcomePageSeen()
        }
        assertEquals(listOf("tx-1"), movements())

        composeRule.runOnUiThread { appLifecycle.currentState = Lifecycle.State.RESUMED }

        composeRule.waitUntilDrawn(hasText(LANDED))
        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `a file still being read leaves nothing to tap on the page that brings it`() {
        openApp()
        val document = HeldDocument(id = "msf:1", json = "fecha,monto")
        openThePicker()

        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Trayendo tu copia…").assertIsDisplayed()
        composeRule.onNode(fromAFile).assertDoesNotExist()
        composeRule.finishReading(document)
    }

    @Test
    fun `coming back from the picker without a file can open it again or go back to the welcome page`() {
        openApp()
        openThePicker()

        composeRule.runOnUiThread { documentPicker.cancel() }

        tapTheFile()
        assertEquals(2, documentPicker.openings)
        composeRule.runOnUiThread { documentPicker.cancel() }
        assertBackOnTheWelcomePage()
    }

    @Test
    fun `leaving a file that cannot be used lands on the welcome page`() {
        openApp()
        pick("fecha,monto")
        composeRule.waitUntilDrawn(hasText("Ese archivo no es una copia de JustChill"))

        composeRule.onNodeWithText("Cancelar").performClick()

        assertBackOnTheWelcomePage()
    }

    @Test
    fun `leaving the question of a copy lands on the welcome page`() {
        host.saveASpend()
        val before: LocalSnapshot = ledger()
        openApp()
        pick(copyFile("snapshot-v6.json"))
        composeRule.waitUntilDrawn(hasText(QUESTION))

        composeRule.onNodeWithText("Cancelar").performClick()

        assertBackOnTheWelcomePage()
        assertEquals(before, ledger())
    }

    private fun assertBackOnTheWelcomePage() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Cancelar").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(FIRST_SPEND).assertIsDisplayed()
        assertFalse(isWelcomePageSeen())
    }

    private fun isWelcomePageSeen(): Boolean = host.get<AppPreferences>().firstLaunchSeen

    private fun movements(): List<String> = ledger().transactions.map { it.transactionId.value }

    private fun ledger(): LocalSnapshot = runBlocking { host.get<SnapshotStore>().export() }

    private fun openThePicker() {
        composeRule.onNodeWithText(HAS_A_COPY).performClick()
        tapTheFile()
    }

    private fun tapTheFile() {
        composeRule.tapOnceDrawn(fromAFile)
        composeRule.waitForIdle()
        assertTrue(documentPicker.isOpen)
    }

    private fun pick(file: String) {
        val document = HeldDocument(id = "msf:${file.hashCode()}", json = file)
        openThePicker()
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.finishReading(document)
    }

    private fun openApp() {
        composeRule.runOnUiThread {
            appLifecycle = LifecycleRegistry(appOwner)
            appLifecycle.currentState = Lifecycle.State.RESUMED
        }
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides appOwner) {
                KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } }
            }
        }
    }
}

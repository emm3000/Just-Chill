package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.testing.FakeBackupAvailability
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertFalse

private const val EMPTY: String = "Todavía no anotas nada"
private const val LANDED: String = "Volvió tu copia del 12 de agosto de 2025, con 1 movimiento y 2 deudas"

@RunWith(RobolectricTestRunner::class)
class BringCopyFromInicioTest {

    private val documentPicker = DocumentPicker()
    private var availability = FakeBackupAvailability(isAvailable = false)

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<BackupAvailability> { availability }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `an empty Inicio opens the page that brings a copy, which offers only a file without the cloud copy`() {
        openApp()

        openTheCopyPage()

        composeRule.onNodeWithText("Desde un archivo").assertIsDisplayed()
        composeRule.onNodeWithText("Desde tu cuenta").assertDoesNotExist()
        assertFalse(documentPicker.isOpen)
    }

    @Test
    fun `where an account can hold copies the page offers both origins`() {
        availability = FakeBackupAvailability(isAvailable = true)
        openApp()

        openTheCopyPage()

        composeRule.onNodeWithText("Desde un archivo").assertIsDisplayed()
        composeRule.onNodeWithText("Desde tu cuenta").assertIsDisplayed()
    }

    @Test
    fun `the copy that lands is told on Inicio over its movements`() {
        openApp()

        bring(copyFile("snapshot-v6.json"))
        composeRule.tapOnceDrawn(hasText("Reemplazar todo"))

        composeRule.waitUntilDrawn(hasText(LANDED))
        composeRule.waitUntilGone(hasText(EMPTY), from = isTab("Inicio"))
        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `a copy that lands over a paused app is told on the way back`() {
        val pausable = PausableHost().apply { resume() }
        composeRule.setContent { documentPicker.Provide { pausable.Content(host.app) } }
        bring(copyFile("snapshot-v6.json"))
        composeRule.waitUntilDrawn(hasText("Reemplazar todo"))
        composeRule.runOnUiThread { pausable.pause() }
        composeRule.onNodeWithText("Reemplazar todo").performClick()
        composeRule.waitUntilGone(hasText("Reemplazar todo"), from = hasText("Desde un archivo"))

        composeRule.runOnUiThread { pausable.resume() }

        composeRule.waitUntilDrawn(hasText(LANDED))
        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `a file that is no copy is refused on the page and changes nothing`() {
        openApp()
        composeRule.waitUntilDrawn(hasText(EMPTY))
        val before: LocalSnapshot = ledger()

        bring("fecha,monto")
        composeRule.waitUntilDrawn(hasText("Ese archivo no es una copia de JustChill"))
        composeRule.onNodeWithText("Cancelar").performClick()

        composeRule.onNodeWithText("Desde un archivo").assertIsDisplayed()
        assertEquals(before, ledger())
    }

    private fun openTheCopyPage() {
        composeRule.waitUntilDrawn(hasText(EMPTY))
        composeRule.onNodeWithText("Traer una copia").performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasText("Desde un archivo"))
    }

    private fun bring(file: String) {
        val document = HeldDocument(id = "msf:1", json = file)
        openTheCopyPage()
        composeRule.onNodeWithText("Desde un archivo").performClick()
        composeRule.waitUntilOpen(documentPicker)
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.finishReading(document)
    }

    private fun ledger(): LocalSnapshot = runBlocking { host.get<SnapshotStore>().export() }

    private fun openApp() {
        composeRule.setContent { KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } } }
    }
}

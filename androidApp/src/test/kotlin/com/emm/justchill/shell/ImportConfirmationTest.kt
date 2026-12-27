package com.emm.justchill.shell

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FIRST_JSON: String = "{\"from\":\"first\"}"
private const val SECOND_JSON: String = "{\"from\":\"second\"}"
private const val IMPORT_FAILED: String = "No pude importar el archivo — capaz está dañado."
private const val UNREACHABLE: String = "Sin conexión — revisa tu internet"
private const val LONGER_THAN_A_MESSAGE_MILLIS: Long = 11_000L

@RunWith(RobolectricTestRunner::class)
class ImportConfirmationTest {

    private val backupRepository = FakeBackupRepository()
    private val documentPicker = DocumentPicker()
    private val first = HeldDocument(id = "msf:1", json = FIRST_JSON, name = "first.json")
    private val second = HeldDocument(id = "msf:2", json = SECOND_JSON, name = "second.json")

    @get:Rule(order = 0)
    val host = AppHostRule(overrides = module { factory<BackupRepository> { backupRepository } })

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the file the dialog names is the one it imports`() {
        openApp()
        offerTheFirstUnderAnOpenPicker()
        composeRule.runOnUiThread { documentPicker.pick(second) }
        second.release()
        waitForTheDialogOf("second.json")

        composeRule.onNodeWithText("Reemplazar todo").performClick()

        composeRule.waitForIdle()
        assertEquals(listOf(SECOND_JSON), backupRepository.imported)
    }

    @Test
    fun `the error of an older file leaves when a newer one is picked`() {
        val broken = HeldDocument(id = "msf:0", json = null)
        openApp()
        openTheImportPicker()
        composeRule.runOnUiThread { documentPicker.pick(broken) }
        composeRule.waitForIdle()
        openTheImportPicker()
        broken.release()
        composeRule.waitUntil { composeRule.onAllNodesWithText(IMPORT_FAILED).fetchSemanticsNodes().isNotEmpty() }

        composeRule.runOnUiThread { documentPicker.pick(second) }
        second.release()
        waitForTheDialogOf("second.json")

        composeRule.onNodeWithText(IMPORT_FAILED).assertDoesNotExist()
    }

    @Test
    fun `the failure of a confirmed import stays when another file is picked`() {
        openApp()
        failTheConfirmedImportUnderAnOpenPicker()

        pickTheSecondAndCancelIt()

        composeRule.onNodeWithText(IMPORT_FAILED).assertIsDisplayed()
    }

    @Test
    fun `the failure of a confirmed import that waits its turn is read after another file is picked`() {
        openApp()
        failAnExport()
        failTheConfirmedImportUnderAnOpenPicker()
        composeRule.onNodeWithText(UNREACHABLE).assertIsDisplayed()
        composeRule.onNodeWithText(IMPORT_FAILED).assertDoesNotExist()

        pickTheSecondAndCancelIt()
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_MESSAGE_MILLIS)

        composeRule.onNodeWithText(IMPORT_FAILED).assertIsDisplayed()
    }

    @Test
    fun `the failure of a confirmed import is not replaced by the read error of a later file`() {
        openApp()
        failTheConfirmedImportUnderAnOpenPicker()
        composeRule.waitUntilTheHostReceivesAReadError { documentPicker.pickUnreadable() }
        openTheImportPicker()

        pickTheSecondAndCancelIt()

        composeRule.onNodeWithText(IMPORT_FAILED).assertIsDisplayed()
    }

    @Test
    fun `a double tap on confirm imports the file once`() {
        openApp()
        offerTheFirstUnderAnOpenPicker()
        val confirm: () -> Boolean = theConfirmTap()

        composeRule.runOnUiThread {
            confirm()
            confirm()
        }

        composeRule.waitForIdle()
        assertEquals(listOf(FIRST_JSON), backupRepository.imported)
        composeRule.onNodeWithText("Espera a que termine la operación en curso.").assertDoesNotExist()
    }

    @Test
    fun `a confirm that lands after a newer pick imports nothing`() {
        openApp()
        offerTheFirstUnderAnOpenPicker()
        val confirm: () -> Boolean = theConfirmTap()

        composeRule.runOnUiThread {
            documentPicker.pick(second)
            confirm()
        }
        second.release()
        waitForTheDialogOf("second.json")

        assertEquals(emptyList(), backupRepository.imported)
    }

    private fun failTheConfirmedImportUnderAnOpenPicker() {
        backupRepository.holdTheNextImport()
        openTheImportPicker()
        composeRule.runOnUiThread { documentPicker.pick(first) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Importar respaldo").performScrollTo().performClick()
        first.release()
        waitForTheDialogOf("first.json")
        composeRule.onNodeWithText("Reemplazar todo").performClick()
        composeRule.onNodeWithText("Reemplazar").performClick()
        backupRepository.failImport(DomainException.DatabaseError(IllegalStateException("disk I/O error")))
        composeRule.waitForIdle()
    }

    private fun pickTheSecondAndCancelIt() {
        composeRule.runOnUiThread { documentPicker.pick(second) }
        second.release()
        waitForTheDialogOf("second.json")
        composeRule.onNodeWithText("Cancelar").performClick()
    }

    private fun failAnExport() {
        composeRule.onNodeWithText("Exportar mi data").performScrollTo().performClick()
        composeRule.onNodeWithText("Respaldo completo").performClick()
        composeRule.waitForIdle()
        backupRepository.failExport(DomainException.NetworkUnavailable(IllegalStateException("offline")))
        composeRule.onNodeWithText(UNREACHABLE).assertIsDisplayed()
    }

    private fun theConfirmTap(): () -> Boolean = checkNotNull(
        composeRule.onNodeWithText("Reemplazar todo").fetchSemanticsNode().config[SemanticsActions.OnClick].action,
    )

    private fun offerTheFirstUnderAnOpenPicker() {
        openTheImportPicker()
        composeRule.runOnUiThread { documentPicker.pick(first) }
        composeRule.waitForIdle()
        openTheImportPicker()
        first.release()
        waitForTheDialogOf("first.json")
    }

    private fun waitForTheDialogOf(name: String) {
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("«$name»", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("«$name»", substring = true).assertIsDisplayed()
    }

    private fun openApp() {
        composeRule.setContent { KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } } }
        composeRule.tab("Más").performClick()
    }

    private fun openTheImportPicker() {
        composeRule.onNodeWithText("Importar respaldo").performScrollTo().performClick()
        composeRule.onNodeWithText("Reemplazar").performClick()
        composeRule.waitForIdle()
    }
}

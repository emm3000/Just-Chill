package com.emm.justchill.shell

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val CONFIRM_IMPORT: String = "¿Reemplazar tu data?"
private const val IMPORT_FAILED: String = "No pude importar el archivo — capaz está dañado."
private const val EXPORT_DONE: String = "Listo, tu data está guardada."

@RunWith(RobolectricTestRunner::class)
class HostRecreationTest {

    private val backupRepository = FakeBackupRepository()
    private val documentPicker = DocumentPicker()

    @get:Rule(order = 0)
    val host = AppHostRule(overrides = module { factory<BackupRepository> { backupRepository } })

    @get:Rule(order = 1)
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the dialog of the file picked to import stays open when the activity is recreated`() {
        openTheImportPicker()
        documentPicker.pickReadable("{}")
        composeRule.waitUntil { composeRule.onAllNodesWithText(CONFIRM_IMPORT).fetchSemanticsNodes().isNotEmpty() }

        recreate()

        composeRule.onNodeWithText(CONFIRM_IMPORT).assertIsDisplayed()
    }

    @Test
    fun `a message held under the pad is still read when the activity is recreated meanwhile`() {
        openTheImportPicker()
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.waitUntilTheHostReceives(IMPORT_FAILED) { documentPicker.pickUnreadable() }

        recreate()
        composeRule.onNodeWithText(IMPORT_FAILED).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.onNodeWithText(IMPORT_FAILED).assertIsDisplayed()
    }

    @Test
    fun `a file still being read when the activity is recreated is offered once it is read`() {
        val document = HeldDocument(id = "msf:1", json = "{}", name = "backup.json")
        openTheImportPicker()
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.waitForIdle()
        document.awaitReadStart()

        recreate()
        document.release()

        composeRule.waitUntil { composeRule.onAllNodesWithText(CONFIRM_IMPORT).fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithText("«backup.json»", substring = true).assertIsDisplayed()
    }

    @Test
    fun `an export is written when the activity is recreated under its file picker`() {
        val file: Uri = Uri.parse("content://cloud/new")
        documentPicker.files.hold(file, text = "")
        showTheApp()
        composeRule.tab("Más").performClick()
        composeRule.onNodeWithText("Exportar mi data").performScrollTo().performClick()
        composeRule.onNodeWithText("Respaldo completo").performClick()
        composeRule.waitForIdle()
        backupRepository.finishExport("{\"from\":\"phone\"}")
        composeRule.waitForIdle()

        recreate()
        composeRule.runOnUiThread { documentPicker.saveOver(file) }

        composeRule.waitUntil { composeRule.onAllNodesWithText(EXPORT_DONE).fetchSemanticsNodes().isNotEmpty() }
        assertEquals("{\"from\":\"phone\"}", documentPicker.files.textOf(file))
    }

    private fun openTheImportPicker() {
        showTheApp()
        composeRule.tab("Más").performClick()
        composeRule.onNodeWithText("Importar respaldo").performScrollTo().performClick()
        composeRule.onNodeWithText("Reemplazar").performClick()
        composeRule.waitForIdle()
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        showTheApp()
        composeRule.waitForIdle()
    }

    private fun showTheApp() {
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.setContent { KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } } }
        }
    }
}

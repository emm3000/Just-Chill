package com.emm.justchill.shell

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeBackupAvailability
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val QUESTION: String = "¿Reemplazar todo lo de este teléfono?"
private const val UNREACHABLE: String = "Sin conexión — revisa tu internet"
private const val EXPORT_DONE: String = "Listo, tu copia quedó guardada."

@RunWith(RobolectricTestRunner::class)
class HostRecreationTest {

    private val backupRepository = FakeBackupRepository()
    private val documentPicker = DocumentPicker()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<BackupRepository> { backupRepository }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = false) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the question about a picked file stays open when the activity is recreated`() {
        host.saveASpend()
        val document = HeldDocument(id = "msf:1", json = copyFile("snapshot-v6.json"))
        openTheImportPicker()
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.finishReading(document)
        composeRule.waitUntilDrawn(hasText(QUESTION))

        recreate()

        composeRule.onNodeWithText(QUESTION).assertIsDisplayed()
    }

    @Test
    fun `a message held under the pad is still read when the activity is recreated meanwhile`() {
        showTheApp()
        composeRule.openAjustes()
        composeRule.askForAFullBackup()
        backupRepository.failExport(DomainException.NetworkUnavailable(IllegalStateException("offline")))
        composeRule.waitUntilDrawn(hasText(UNREACHABLE))
        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()

        recreate()
        composeRule.onNodeWithText(UNREACHABLE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.onNodeWithText(UNREACHABLE).assertIsDisplayed()
    }

    @Test
    fun `a file still being read when the activity is recreated is asked about once it is read`() {
        host.saveASpend()
        val document = HeldDocument(id = "msf:1", json = copyFile("snapshot-v6.json"))
        openTheImportPicker()
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.waitForIdle()
        document.awaitReadStart()

        recreate()
        composeRule.finishReading(document, reads = 2)

        composeRule.waitUntilDrawn(hasText(QUESTION))
        composeRule.onNodeWithText(QUESTION).assertIsDisplayed()
    }

    @Test
    fun `a file saved first comes back to the question when the activity is recreated under its picker`() {
        host.saveASpend()
        val file: Uri = Uri.parse("content://cloud/new")
        val document = HeldDocument(id = "msf:1", json = copyFile("snapshot-v6.json"))
        documentPicker.files.hold(file, text = "")
        openTheImportPicker()
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.finishReading(document)
        composeRule.waitUntilDrawn(hasText(QUESTION))
        composeRule.onNodeWithText("Guardar antes en un archivo").performScrollTo().performClick()
        backupRepository.finishExport("""{"from":"phone"}""")
        composeRule.waitUntilOpen(documentPicker)

        recreate()
        composeRule.runOnUiThread { documentPicker.saveOver(file) }

        composeRule.waitUntilDrawn(hasText("Listo, ya guardaste lo de ahora"))
        composeRule.onNodeWithText(QUESTION).assertIsDisplayed()
        assertEquals("""{"from":"phone"}""", documentPicker.files.textOf(file))
    }

    @Test
    fun `a file saved first is still asked for when the activity is recreated while it is prepared`() {
        host.saveASpend()
        val document = HeldDocument(id = "msf:1", json = copyFile("snapshot-v6.json"))
        openTheImportPicker()
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.finishReading(document)
        composeRule.waitUntilDrawn(hasText(QUESTION))
        composeRule.onNodeWithText("Guardar antes en un archivo").performScrollTo().performClick()

        recreate()
        val openingsMeanwhile: Int = documentPicker.openings
        backupRepository.finishExport("""{"from":"phone"}""")

        composeRule.waitUntilOpen(documentPicker)
        assertEquals(listOf(1, 2), listOf(openingsMeanwhile, documentPicker.openings))
    }

    @Test
    fun `an export is written when the activity is recreated under its file picker`() {
        val file: Uri = Uri.parse("content://cloud/new")
        documentPicker.files.hold(file, text = "")
        showTheApp()
        composeRule.openAjustes()
        composeRule.askForAFullBackup()
        backupRepository.finishExport("""{"from":"phone"}""")
        composeRule.waitUntilOpen(documentPicker)

        recreate()
        composeRule.runOnUiThread { documentPicker.saveOver(file) }

        composeRule.waitUntilDrawn(hasText(EXPORT_DONE))
        assertEquals("""{"from":"phone"}""", documentPicker.files.textOf(file))
    }

    private fun openTheImportPicker() {
        showTheApp()
        composeRule.openAjustes()
        composeRule.openTheCopyPageFromAjustes()
        composeRule.openTheImportPicker()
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

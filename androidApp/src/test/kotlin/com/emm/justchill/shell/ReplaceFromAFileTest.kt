package com.emm.justchill.shell

import android.net.Uri
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.backup.replaceAllWith
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.testing.FakeBackupAvailability
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val QUESTION: String = "¿Reemplazar todo lo de este teléfono?"
private const val LANDED: String = "Volvió tu copia del 12 de agosto de 2025, con 1 movimiento y 2 deudas"
private const val SAVE_FIRST: String = "Guardar antes en un archivo"
private const val CUT_FILE: String =
    "El archivo quedó incompleto y no sirve como copia. Lo de este teléfono no cambió."
private const val CUT_FILE_AFTER_LEAVING: String =
    "El archivo quedó incompleto y no sirve como copia. Guárdala otra vez."
private const val LONGER_THAN_A_MESSAGE_MILLIS: Long = 11_000L

@RunWith(RobolectricTestRunner::class)
class ReplaceFromAFileTest {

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

    @Test
    fun `a confirmed copy takes the place of the ledger`() {
        host.saveASpend()
        openApp()
        pick(copyFile("snapshot-v6.json"))
        composeRule.waitUntilDrawn(hasText(QUESTION))
        assertEquals(listOf("menu"), movements())

        composeRule.onNodeWithText("Reemplazar todo").performClick()

        composeRule.waitUntilDrawn(hasText(LANDED))
        composeRule.onNodeWithText(QUESTION).assertDoesNotExist()
        assertEquals(listOf("tx-1"), movements())
    }

    @Test
    fun `an untouched ledger takes the copy with no question`() {
        openApp()

        pick(copyFile("snapshot-v6.json"))

        composeRule.waitUntilDrawn(hasText(LANDED))
        assertEquals(listOf("tx-1"), movements())
    }

    @Test
    fun `a movement that cannot be read is told over an untouched ledger before the rest comes`() {
        val file: String = copyFile("snapshot-v6.json").replace(
            oldValue = "\"transactions\": [",
            newValue = """"transactions": [{"transactionId":"tx-unread","type":"Transfer","amountCents":100,""" +
                """"description":"","occurredAt":"2026-05-23T09:33:20","accountId":"acc-1","categoryId":null},""",
        )
        openApp()

        pick(file)

        composeRule.waitUntilDrawn(hasText("No pudimos leer 1 cosa de esta copia. No vas a traerla."))
        assertEquals(emptyList(), movements())
        composeRule.onNodeWithText("Reemplazar todo").performClick()
        composeRule.waitUntilDrawn(hasText(LANDED))
        assertEquals(listOf("tx-1"), movements())
    }

    @Test
    fun `cancelling leaves every row as it was`() {
        host.saveASpend()
        val before: LocalSnapshot = ledger()
        openApp()
        pick(copyFile("snapshot-v6.json"))
        composeRule.waitUntilDrawn(hasText(QUESTION))

        composeRule.onNodeWithText("Cancelar").performClick()
        composeRule.waitForIdle()

        assertEquals(before, ledger())
    }

    @Test
    fun `a movement noted under the question is asked about before it is lost`() {
        openAppWithTheQuestion()
        val asked: LocalSnapshot = ledger()
        runBlocking { host.get<SnapshotStore>().replaceAllWith(asked.copy(transactions = emptyList())) }

        composeRule.onNodeWithText("Reemplazar todo").performClick()

        composeRule.waitUntilDrawn(hasText("Mira otra vez", substring = true))
        assertEquals(emptyList(), movements())
    }

    @Test
    fun `a file that cannot be used says why with the ledger as it was`() {
        host.saveASpend()
        val before: LocalSnapshot = ledger()
        val whole: String = copyFile("snapshot-v6.json")
        val titleByFile: Map<String?, String> = mapOf(
            "" to "Ese archivo está vacío",
            "fecha,monto" to "Ese archivo no es una copia de JustChill",
            whole.take(whole.length / 2) to "Esa copia está dañada",
            whole.replace("\"schemaVersion\": 6", "\"schemaVersion\": 99") to "Esa copia es de una versión más nueva",
            null to "No pudimos leer ese archivo",
        )
        openApp()

        for ([file: String?, title: String] in titleByFile) {
            pick(file)

            composeRule.waitUntilDrawn(hasText(title))
            composeRule.onNodeWithText(title).assertIsDisplayed()
            composeRule.onNodeWithText("Cancelar").performClick()
            composeRule.waitForIdle()
        }
        assertEquals(before, ledger())
    }

    @Test
    fun `no other file can be chosen while one is being read`() {
        host.saveASpend()
        val document = HeldDocument(id = "msf:1", json = copyFile("snapshot-v6.json"))
        openApp()
        composeRule.openTheImportPicker()
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.waitUntilDrawn(hasText("Trayendo tu copia…"))

        composeRule.onNode(hasText("Desde un archivo") and hasClickAction()).assertDoesNotExist()

        composeRule.finishReading(document)
        composeRule.waitUntilDrawn(hasText(QUESTION))
    }

    @Test
    fun `a double tap on confirm replaces once`() {
        openAppWithTheQuestion()
        val confirm: () -> Boolean = checkNotNull(
            composeRule.onNodeWithText("Reemplazar todo").fetchSemanticsNode().config[SemanticsActions.OnClick].action,
        )

        composeRule.runOnUiThread {
            val _: Boolean = confirm()
            val _: Boolean = confirm()
        }

        composeRule.waitUntilDrawn(hasText(LANDED))
        composeRule.onNodeWithText("Espera a que termine", substring = true).assertDoesNotExist()
    }

    @Test
    fun `what is saved first brings the phone back`() {
        val file: Uri = Uri.parse("content://cloud/new")
        documentPicker.files.hold(file, text = "")
        openAppWithTheQuestion()
        val before: LocalSnapshot = ledger()
        askWhereToSaveFirst()
        composeRule.runOnUiThread { documentPicker.saveOver(file) }
        composeRule.waitUntilDrawn(hasText("Listo, ya guardaste lo de ahora"))
        composeRule.onNodeWithText("Reemplazar todo").performClick()
        composeRule.waitUntilDrawn(hasText(LANDED))
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_MESSAGE_MILLIS)

        openTheCopyPage()
        pick(checkNotNull(documentPicker.files.textOf(file)))
        composeRule.waitUntilDrawn(hasText(QUESTION))
        composeRule.onNodeWithText("Reemplazar todo").performClick()

        composeRule.waitUntilDrawn(hasText("Volvió tu copia del 15 de agosto", substring = true))
        assertEquals(before, ledger())
    }

    @Test
    fun `cancelling where to save comes back to the question`() {
        openAppWithTheQuestion()
        askWhereToSaveFirst()

        composeRule.runOnUiThread { documentPicker.cancel() }
        composeRule.waitUntilDrawn(hasText(SAVE_FIRST) and hasClickAction())

        composeRule.onNodeWithText(QUESTION).assertIsDisplayed()
        composeRule.onNodeWithText("Así puedes volver a como está ahora").assertExists()
        assertEquals(listOf("menu"), movements())
        composeRule.onNodeWithText("Reemplazar todo").performClick()
        composeRule.waitUntilDrawn(hasText(LANDED))
    }

    @Test
    fun `a file cut halfway after leaving the page is told on Ajustes`() {
        val write: HeldWrite = savePhoneFirstHeldHalfway()
        composeRule.onNodeWithText("Cancelar").performClick()
        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.waitUntilDrawn(hasText("Guardar en un archivo"))

        write.breakIt()

        composeRule.waitUntilDrawn(hasText(CUT_FILE_AFTER_LEAVING))
    }

    @Test
    fun `a file cut halfway under the open question is told only in it`() {
        val write: HeldWrite = savePhoneFirstHeldHalfway()

        write.breakIt()

        composeRule.waitUntilDrawn(hasText(CUT_FILE) and hasAnyAncestor(isDialog()))
        composeRule.waitForIdle()
        composeRule.onNode(hasText("El archivo quedó incompleto", substring = true) and !hasAnyAncestor(isDialog()))
            .assertDoesNotExist()
    }

    @Test
    fun `an amount edited after the save has to be saved again`() {
        val file: Uri = Uri.parse("content://cloud/new")
        documentPicker.files.hold(file, text = "")
        openAppWithTheQuestion()
        askWhereToSaveFirst()
        composeRule.runOnUiThread { documentPicker.saveOver(file) }
        composeRule.waitUntilDrawn(hasText("Listo, ya guardaste lo de ahora"))
        val saved: LocalSnapshot = ledger()
        val edited: LocalSnapshot =
            saved.copy(transactions = saved.transactions.map { it.copy(amount = Money(990L)) })
        runBlocking { host.get<SnapshotStore>().replaceAllWith(edited) }

        composeRule.onNodeWithText("Reemplazar todo").performClick()

        composeRule.waitUntilDrawn(hasText("Mira otra vez", substring = true))
        composeRule.waitUntilDrawn(hasText(SAVE_FIRST) and hasClickAction())
        assertEquals(edited, ledger())
    }

    @Test
    fun `two quick taps on the file open one picker`() {
        openApp()
        composeRule.openTheImportPicker()
        composeRule.openTheImportPicker()

        assertEquals(1, documentPicker.openings)
    }

    @Test
    fun `a cancelled picker can be opened again`() {
        openApp()
        composeRule.openTheImportPicker()
        composeRule.runOnUiThread { documentPicker.cancel() }

        composeRule.openTheImportPicker()

        assertEquals(2, documentPicker.openings)
    }

    private fun savePhoneFirstHeldHalfway(): HeldWrite {
        val target: Uri = Uri.parse("content://cloud/copy")
        documentPicker.files.hold(target, text = "")
        val write = HeldWrite(documentPicker.files.truncated(target))
        documentPicker.openForWriting(target) { write }
        openAppWithTheQuestion()
        askWhereToSaveFirst()
        composeRule.runOnUiThread { documentPicker.saveOver(target) }
        composeRule.waitForIdle()
        write.awaitHalf()
        return write
    }

    private fun askWhereToSaveFirst() {
        composeRule.onNodeWithText(SAVE_FIRST).performScrollTo().performClick()
        composeRule.waitUntilOpen(documentPicker)
        composeRule.waitUntilDrawn(hasText(SAVE_FIRST) and !hasClickAction())
    }

    private fun openAppWithTheQuestion() {
        host.saveASpend()
        openApp()
        pick(copyFile("snapshot-v6.json"))
        composeRule.waitUntilDrawn(hasText(QUESTION))
    }

    private fun pick(file: String?) {
        val document = HeldDocument(id = "msf:${file.hashCode()}", json = file)
        composeRule.openTheImportPicker()
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.finishReading(document)
    }

    private fun movements(): List<String> = ledger().transactions.map { it.transactionId.value }

    private fun ledger(): LocalSnapshot = runBlocking { host.get<SnapshotStore>().export() }

    private fun openApp() {
        composeRule.setContent { KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } } }
        openTheCopyPage()
    }

    private fun openTheCopyPage() {
        composeRule.openAjustes()
        composeRule.openTheCopyPageFromAjustes()
    }
}

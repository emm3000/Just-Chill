package com.emm.justchill.feature.loan.editpayment

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.feature.loan.EditedLedger
import com.emm.justchill.feature.loan.PageRule
import com.emm.justchill.feature.loan.cursor
import com.emm.justchill.feature.loan.editor.LoanOrPaymentWriteFailure
import com.emm.justchill.feature.loan.goBack
import com.emm.justchill.feature.loan.inOneFrame
import com.emm.justchill.feature.loan.noteField
import com.emm.justchill.feature.loan.pressingDone
import com.emm.justchill.feature.loan.show
import com.emm.justchill.feature.loan.shownText
import com.emm.justchill.feature.loan.tapping
import com.emm.justchill.feature.loan.type
import com.emm.justchill.feature.loan.typing
import com.emm.justchill.feature.loan.undoTyping
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@RunWith(RobolectricTestRunner::class)
class EditPaymentNoteTypingTest {

    @get:Rule
    val composeRule: PageRule = createAndroidComposeRule<ComponentActivity>()

    private val tooLong: String = "a".repeat(200)
    private val ledger: EditedLedger = EditedLedger()
    private var viewModel: EditPaymentViewModel = ledger.openPayment()
    private val page: EditPaymentPage.Editing get() = assertNotNull(viewModel.state.value.editing)
    private val storedNote: String get() = ledger.rows.payments.value.single().note

    @Test
    fun `every way of closing the note keeps the letter typed in its frame`() {
        val ways: Map<String, () -> () -> Boolean> = mapOf(
            "Listo" to { composeRule.onNodeWithText("Listo").tapping() },
            "done key" to { composeRule.noteField().pressingDone() },
            "Back" to { ::goBack },
            "outside" to { composeRule.onNodeWithContentDescription("Cerrar hoja").tapping() },
        )

        val kept: Map<String, String> = ways.mapValues { [_, way: () -> () -> Boolean] ->
            openNote("Tax")
            composeRule.inOneFrame(composeRule.noteField().typing("i"), way())
            page.note
        }

        assertEquals(ways.mapValues { "Taxi" }, kept)
    }

    @Test
    fun `a note brought back by undo is the one stored`() {
        openNote("Taxi")
        composeRule.noteField().performTextReplacement("Menú")
        composeRule.undoTyping(composeRule.noteField())
        assertEquals("Taxi", composeRule.noteField().shownText())

        closeTheNote()
        save()

        assertEquals("Taxi", storedNote)
    }

    @Test
    fun `a note is stored as it is shown after a save that fails`() {
        openNote("")
        composeRule.type(composeRule.noteField(), "Taxi")
        closeTheNote()
        saveFailing()
        viewModel.onIntent(EditPaymentIntent.SheetRequested(EditPaymentSheet.Note))
        composeRule.waitForIdle()
        assertEquals("Taxi", composeRule.noteField().shownText())

        closeTheNote()
        save()

        assertEquals("Taxi", storedNote)
    }

    @Test
    fun `a note that came back after a recreation is stored as it is shown`() {
        openNote("Menú")
        composeRule.type(composeRule.noteField(), " con Ana")
        composeRule.noteField().performTextInputSelection(TextRange(4))
        recreate()
        assertEquals("Menú con Ana" to TextRange(4), composeRule.noteField().run { shownText() to cursor() })

        closeTheNote()
        save()

        assertEquals("Menú con Ana", storedNote)
    }

    @Test
    fun `the space being typed is there after a recreation`() {
        openNote("Menú")
        composeRule.type(composeRule.noteField(), " ")

        recreate()

        assertEquals("Menú " to TextRange(5), composeRule.noteField().run { shownText() to cursor() })
    }

    @Test
    fun `the spaces at the ends are not stored`() {
        openNote("")
        composeRule.type(composeRule.noteField(), " Taxi ")

        closeTheNote()
        save()

        assertEquals("Taxi", storedNote)
    }

    @Test
    fun `a note that does not fit leaves the one there was`() {
        viewModel.note("Taxi")

        viewModel.note("a".repeat(121))

        assertEquals("Taxi", page.note)
    }

    @Test
    fun `nothing told by the sheet of the note after it closed changes the page`() {
        viewModel.note("Taxi")
        val closed: EditPaymentPage.Editing = page

        listOf(
            EditPaymentIntent.NoteChanged("Menú"),
            EditPaymentIntent.NoteClosed("Menú"),
        ).forEach { late: EditPaymentIntent ->
            viewModel.onIntent(late)
            assertEquals(closed, page, "$late")
        }
    }

    @Test
    fun `a note stored over the limit can be shortened`() {
        store(tooLong)
        openTheNote()

        composeRule.noteField().performTextReplacement("a".repeat(150))
        closeTheNote()
        save()

        assertEquals("a".repeat(150), storedNote)
    }

    @Test
    fun `a note stored over the limit is not cut by opening it`() {
        store(tooLong)
        openTheNote()

        closeTheNote()

        assertEquals(tooLong to false, page.run { note to hasChanges })
    }

    @Test
    fun `a shortened note over the limit comes back whole with undo`() {
        store(tooLong)
        openTheNote()
        composeRule.noteField().performTextReplacement("Taxi")
        composeRule.undoTyping(composeRule.noteField())

        closeTheNote()

        assertEquals(tooLong to false, page.run { note to hasChanges })
    }

    @Test
    fun `an untouched note with spaces at its ends is no change`() {
        store(" Taxi ")
        openTheNote()

        closeTheNote()

        assertEquals(false, page.hasChanges)
    }

    @Test
    fun `a space typed after the note is no change`() {
        openTheNote()
        composeRule.type(composeRule.noteField(), " ")

        closeTheNote()

        assertEquals(false, page.hasChanges)
    }

    @Test
    fun `closing the note as it was keeps the failure of the save`() {
        viewModel.note("Taxi")
        saveFailing()
        openTheNote()

        closeTheNote()

        assertEquals(LoanOrPaymentWriteFailure.NotSaved, page.writing.failure)
    }

    @Test
    fun `an untouched note that the ledger changes is shown as it is stored`() {
        openTheNote()

        store("Menú")

        assertEquals("Menú", composeRule.noteField().shownText())
    }

    @Test
    fun `an untouched note that the ledger changes is no change`() {
        openTheNote()
        store("Menú")

        closeTheNote()

        assertEquals("Menú" to false, page.run { note to hasChanges })
    }

    @Test
    fun `a note being typed stays when the ledger changes it`() {
        openNote("Taxi")

        store("Menú")

        assertEquals("Taxi", composeRule.noteField().shownText())
    }

    @Test
    fun `the cursor in a note being typed stays when the ledger changes it`() {
        openNote("Taxi")
        composeRule.type(composeRule.noteField(), " a casa")
        composeRule.noteField().performTextInputSelection(TextRange(4))

        store("Menú")

        assertEquals(TextRange(4), composeRule.noteField().cursor())
    }

    @Test
    fun `after the process ends the note is shown as it is stored`() {
        store("Menú")
        openNote("Taxi")
        viewModel = ledger.openPayment()
        recreate()

        openTheNote()

        assertEquals("Menú", composeRule.noteField().shownText())
    }

    private fun openNote(text: String) {
        viewModel.onIntent(EditPaymentIntent.SheetRequested(EditPaymentSheet.Note))
        viewModel.onIntent(EditPaymentIntent.NoteChanged(text))
        showPage()
    }

    private fun openTheNote() {
        viewModel.onIntent(EditPaymentIntent.SheetRequested(EditPaymentSheet.Note))
        showPage()
    }

    private fun showPage() {
        composeRule.show {
            val state: EditPaymentUiState by viewModel.state.collectAsStateWithLifecycle()
            EditPaymentScreen(state = state, onIntent = viewModel::onIntent)
        }
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        showPage()
    }

    private fun closeTheNote() {
        composeRule.onNode(hasText("Listo") and hasAnyAncestor(isDialog())).performClick()
        composeRule.waitForIdle()
    }

    private fun save() {
        viewModel.onIntent(EditPaymentIntent.SaveClicked)
        composeRule.waitForIdle()
    }

    private fun saveFailing() {
        ledger.rows.refusal = DomainException.DatabaseError(IllegalStateException("locked"), isDefect = false)
        save()
        ledger.rows.refusal = null
    }

    private fun store(note: String) {
        ledger.rows.payments.value =
            ledger.rows.payments.value.map { payment: LoanPayment -> payment.copy(note = note) }
        composeRule.waitForIdle()
    }
}

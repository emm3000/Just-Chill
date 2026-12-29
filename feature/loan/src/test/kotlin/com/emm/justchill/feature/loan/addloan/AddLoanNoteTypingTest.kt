package com.emm.justchill.feature.loan.addloan

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import com.emm.justchill.feature.loan.PageRule
import com.emm.justchill.feature.loan.cursor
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
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AddLoanNoteTypingTest {

    @get:Rule
    val composeRule: PageRule = createAndroidComposeRule<ComponentActivity>()

    private val ledger: AddLoanLedger = AddLoanLedger()
    private var pad: AddLoanViewModel = ledger.openPad()
    private val storedNote: String get() = ledger.loans.written.single().note

    @Test
    fun `every way of closing the note keeps the letter typed in its frame`() {
        val ways: Map<String, () -> () -> Boolean> = mapOf(
            "Listo" to { composeRule.onNodeWithText("Listo").tapping() },
            "done key" to { composeRule.noteField().pressingDone() },
            "Back" to { ::goBack },
            "outside" to { composeRule.onNodeWithContentDescription("Close sheet").tapping() },
        )

        val kept: Map<String, String> = ways.mapValues { (_, way: () -> () -> Boolean) ->
            openNote("Tax")
            composeRule.inOneFrame(composeRule.noteField().typing("i"), way())
            pad.state.value.note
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
        pad.onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.Note))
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
        pad.note("Taxi")

        pad.note("a".repeat(121))

        assertEquals("Taxi", pad.state.value.note)
    }

    @Test
    fun `nothing told by the sheet of the note after it closed changes the page`() {
        pad.note("Taxi")
        val closed: AddLoanUiState = pad.state.value

        listOf(
            AddLoanIntent.OnNoteChange("Menú"),
            AddLoanIntent.OnNoteClosed("Menú"),
        ).forEach { late: AddLoanIntent ->
            pad.onIntent(late)
            assertEquals(closed, pad.state.value, "$late")
        }
    }

    @Test
    fun `a note that came back after the process ended is stored as it is shown`() {
        openNote("Menú")
        composeRule.type(composeRule.noteField(), " con ")
        pad = ledger.openPadAfterProcessDeath()
        recreate()
        assertEquals("Menú con ", composeRule.noteField().shownText())

        composeRule.type(composeRule.noteField(), "Ana")
        closeTheNote()
        save()

        assertEquals("Menú con Ana", storedNote)
    }

    @Test
    fun `a note does not change while the debt is being saved`() {
        openNote("Taxi")
        startWriting()

        composeRule.type(composeRule.noteField(), "s")

        assertEquals("Taxi", composeRule.noteField().shownText())
    }

    @Test
    fun `the sheet of the note closes while the debt is being saved`() {
        openNote("Taxi")
        startWriting()

        closeTheNote()

        assertEquals("Taxi" to null, pad.state.value.run { note to openSheet })
    }

    private fun startWriting() {
        ledger.loans.gate = CompletableDeferred()
        save()
    }

    private fun openNote(text: String) {
        pad.onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.Note))
        pad.onIntent(AddLoanIntent.OnNoteChange(text))
        showPage()
    }

    private fun showPage() {
        composeRule.show { AddLoanScreen(vm = pad, onClose = {}, onSave = {}) }
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        showPage()
    }

    private fun closeTheNote() {
        composeRule.onNodeWithText("Listo").performClick()
        composeRule.waitForIdle()
    }

    private fun save() {
        if (!pad.state.value.hasAmount) pad.press("50")
        pad.tap("Luis")
        composeRule.waitForIdle()
    }

    private fun saveFailing() {
        ledger.loans.refusals = 1
        save()
    }
}

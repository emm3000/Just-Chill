package com.emm.justchill.feature.transaction.capture

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import com.emm.justchill.feature.transaction.PageRule
import com.emm.justchill.feature.transaction.cursor
import com.emm.justchill.feature.transaction.goBack
import com.emm.justchill.feature.transaction.inOneFrame
import com.emm.justchill.feature.transaction.noteField
import com.emm.justchill.feature.transaction.pressingDone
import com.emm.justchill.feature.transaction.show
import com.emm.justchill.feature.transaction.shownText
import com.emm.justchill.feature.transaction.tapping
import com.emm.justchill.feature.transaction.type
import com.emm.justchill.feature.transaction.typing
import com.emm.justchill.feature.transaction.undoTypingIn
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class PadNoteTypingTest {

    @get:Rule
    val composeRule: PageRule = createAndroidComposeRule<ComponentActivity>()

    private val ledger: PadLedger = PadLedger()
    private var pad: AddTransactionViewModel = ledger.openPad()
    private val storedNote: String get() = ledger.transactions.written.single().description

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
        composeRule.undoTypingIn(composeRule.noteField())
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
        pad.onIntent(AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Note))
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
        val closed: AddTransactionUiState = pad.state.value

        listOf(
            AddTransactionIntent.OnNoteChange("Menú"),
            AddTransactionIntent.OnNoteClosed("Menú"),
        ).forEach { late: AddTransactionIntent ->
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

    private fun openNote(text: String) {
        pad.onIntent(AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Note))
        pad.onIntent(AddTransactionIntent.OnNoteChange(text))
        showPage()
    }

    private fun showPage() {
        composeRule.show { AddTransactionScreen(vm = pad, onClose = {}, onSave = {}) }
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
        if (!pad.state.value.hasAmount) pad.press("18")
        pad.tap(food)
        composeRule.waitForIdle()
    }

    private fun saveFailing() {
        ledger.transactions.refusals = 1
        save()
    }
}

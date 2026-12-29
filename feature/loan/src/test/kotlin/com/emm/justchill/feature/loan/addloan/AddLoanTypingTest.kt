package com.emm.justchill.feature.loan.addloan

import androidx.activity.ComponentActivity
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
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.feature.loan.PageRule
import com.emm.justchill.feature.loan.cursor
import com.emm.justchill.feature.loan.goBack
import com.emm.justchill.feature.loan.inOneFrame
import com.emm.justchill.feature.loan.interestField
import com.emm.justchill.feature.loan.nameField
import com.emm.justchill.feature.loan.pressingDone
import com.emm.justchill.feature.loan.show
import com.emm.justchill.feature.loan.shownText
import com.emm.justchill.feature.loan.tapping
import com.emm.justchill.feature.loan.toldError
import com.emm.justchill.feature.loan.type
import com.emm.justchill.feature.loan.typing
import com.emm.justchill.feature.loan.undoTyping
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SAVE: String = "Guardar S/\u00A050.00"
private const val ABOVE_THE_LIMIT: String = "El interés llega hasta 100%"

@RunWith(RobolectricTestRunner::class)
class AddLoanTypingTest {

    @get:Rule
    val composeRule: PageRule = createAndroidComposeRule<ComponentActivity>()

    private val ledger: AddLoanLedger = AddLoanLedger()
    private var pad: AddLoanViewModel = ledger.openPad()

    @Test
    fun `a letter typed in the frame of the button is saved`() {
        openName("Bet")

        composeRule.inOneFrame(composeRule.nameField().typing("o"), composeRule.onNodeWithText(SAVE).tapping())

        assertEquals("Beto", savedLoan().personName)
    }

    @Test
    fun `a letter typed in the frame of the done key is saved`() {
        openName("Bet")

        composeRule.inOneFrame(composeRule.nameField().typing("o"), composeRule.nameField().pressingDone())

        assertEquals("Beto", savedLoan().personName)
    }

    @Test
    fun `the reader named in the frame of the last letter is told why they are refused`() {
        openName("T")

        composeRule.inOneFrame(composeRule.nameField().typing("ú"), composeRule.nameField().pressingDone())

        assertEquals("Tú no puedes ser la otra persona", composeRule.toldError(composeRule.nameField()))
        assertEquals(emptyList(), ledger.loans.written)
    }

    @Test
    fun `a name brought back by undo is the one saved`() {
        openName("Beto")
        composeRule.nameField().performTextReplacement("Carla")
        composeRule.undoTyping(composeRule.nameField())
        assertEquals("Beto", composeRule.nameField().shownText())

        saveTheName()

        assertEquals("Beto", savedLoan().personName)
    }

    @Test
    fun `an undo during a save that fails is what the next save stores`() {
        openName("Beto")
        composeRule.nameField().performTextReplacement("Carla")
        composeRule.waitForIdle()
        val held: CompletableDeferred<Unit> = CompletableDeferred()
        ledger.loans.gate = held
        ledger.loans.refusals = 1
        saveTheName()
        composeRule.undoTyping(composeRule.nameField())
        held.complete(Unit)
        composeRule.waitForIdle()
        assertEquals("Beto" to "Beto", composeRule.nameField().shownText() to pad.state.value.otherPersonName)

        saveTheName()

        assertEquals("Beto", savedLoan().personName)
    }

    @Test
    fun `a name does not change while it is being saved`() {
        openName("Beto")
        ledger.loans.gate = CompletableDeferred()
        saveTheName()

        composeRule.type(composeRule.nameField(), "s")

        assertEquals("Beto", composeRule.nameField().shownText())
    }

    @Test
    fun `a name that came back after a recreation is saved as it is shown`() {
        openName("Bet")
        composeRule.type(composeRule.nameField(), "o")
        composeRule.nameField().performTextInputSelection(TextRange(1, 3))
        recreate()
        assertEquals("Beto" to TextRange(1, 3), composeRule.nameField().run { shownText() to cursor() })

        saveTheName()

        assertEquals("Beto", savedLoan().personName)
    }

    @Test
    fun `a name that came back after the process ended is saved as it is shown`() {
        openName("Bet")
        composeRule.type(composeRule.nameField(), "o")
        endTheProcess()
        assertEquals("Beto", composeRule.nameField().shownText())

        saveTheName()

        assertEquals("Beto", savedLoan().personName)
    }

    @Test
    fun `the people offered follow the name as it is typed`() {
        openName("")

        composeRule.type(composeRule.nameField(), "lui")

        assertEquals(listOf("Luis"), pad.state.value.peopleNamedLikeTheOther)
    }

    @Test
    fun `somebody offered is saved whatever the field holds`() {
        openName("lu")

        composeRule.inOneFrame(
            composeRule.nameField().typing("cas"),
            composeRule.onNode(hasText("Luis") and hasAnyAncestor(isDialog())).tapping(),
        )

        assertEquals("Luis", savedLoan().personName)
    }

    @Test
    fun `every way of closing the interest keeps the digit typed in its frame`() {
        val ways: Map<String, () -> () -> Boolean> = mapOf(
            "Listo" to { composeRule.onNodeWithText("Listo").tapping() },
            "done key" to { composeRule.interestField().pressingDone() },
            "Back" to { ::goBack },
            "outside" to { composeRule.onNodeWithContentDescription("Close sheet").tapping() },
        )

        val kept: Map<String, String> = ways.mapValues { (_, way: () -> () -> Boolean) ->
            openInterest("1")
            composeRule.inOneFrame(composeRule.interestField().typing("2"), way())
            pad.state.value.interest.text
        }

        assertEquals(ways.mapValues { "12" }, kept)
    }

    @Test
    fun `an interest brought back by undo is the one saved`() {
        openInterest("10")
        composeRule.interestField().performTextReplacement("25")
        composeRule.undoTyping(composeRule.interestField())
        assertEquals("10", composeRule.interestField().shownText())

        closeTheInterest()
        saveForLuis()

        assertEquals(1_000, savedLoan().interestBps)
    }

    @Test
    fun `an interest is still shown and saved after a save that fails`() {
        openInterest("")
        composeRule.type(composeRule.interestField(), "7,5")
        closeTheInterest()
        ledger.loans.refusals = 1
        saveForLuis()
        pad.onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.Interest))
        composeRule.waitForIdle()
        assertEquals("7,5", composeRule.interestField().shownText())

        closeTheInterest()
        saveForLuis()

        assertEquals(750, savedLoan().interestBps)
    }

    @Test
    fun `an interest that came back after a recreation is saved as it is shown`() {
        openInterest("")
        composeRule.type(composeRule.interestField(), "12,5")
        composeRule.interestField().performTextInputSelection(TextRange(1))
        recreate()
        assertEquals("12,5" to TextRange(1), composeRule.interestField().run { shownText() to cursor() })

        closeTheInterest()
        saveForLuis()

        assertEquals(1_250, savedLoan().interestBps)
    }

    @Test
    fun `an interest that came back after the process ended is saved as it is shown`() {
        openInterest("")
        composeRule.type(composeRule.interestField(), "12,5")
        endTheProcess()
        assertEquals("12,5", composeRule.interestField().shownText())

        closeTheInterest()
        saveForLuis()

        assertEquals(1_250, savedLoan().interestBps)
    }

    @Test
    fun `what is no interest does not reach the end of the field`() {
        openInterest("12.34")

        listOf("5", ".", ",", "a", " ", "%").forEach { refused: String ->
            composeRule.type(composeRule.interestField(), refused)
            assertEquals("12.34", composeRule.interestField().shownText(), "after \"$refused\"")
        }
    }

    @Test
    fun `what is no interest does not reach the middle of the field`() {
        openInterest("12.34")
        composeRule.interestField().performTextInputSelection(TextRange(1))

        listOf("5", ".", ",", "a", " ", "%", "0.5").forEach { refused: String ->
            composeRule.type(composeRule.interestField(), refused)
            assertEquals("12.34", composeRule.interestField().shownText(), "after \"$refused\"")
        }
    }

    @Test
    fun `a pasted text that is no interest leaves the field as it was`() {
        openInterest("12")

        listOf("abc", "1.234", "1.2.3", "101").forEach { pasted: String ->
            composeRule.interestField().performTextReplacement(pasted)
            composeRule.waitForIdle()
            assertEquals("12", composeRule.interestField().shownText(), "after \"$pasted\"")
        }
    }

    @Test
    fun `an interest pasted with its sign is saved`() {
        openInterest("")
        composeRule.type(composeRule.interestField(), "10 %")

        closeTheInterest()
        saveForLuis()

        assertEquals(1_000, savedLoan().interestBps)
    }

    @Test
    fun `an interest above the limit is told until the next edit is taken`() {
        openInterest("10")
        composeRule.type(composeRule.interestField(), "1")
        val told: String? = composeRule.toldError(composeRule.interestField())

        composeRule.interestField().performTextReplacement("9")
        composeRule.waitForIdle()

        assertEquals(listOf(ABOVE_THE_LIMIT, null), listOf(told, composeRule.toldError(composeRule.interestField())))
    }

    @Test
    fun `an interest refused twice is told twice`() {
        openInterest("10")

        repeat(2) { composeRule.type(composeRule.interestField(), "1") }

        assertEquals("10" to 2, pad.state.value.interest.run { text to refusalCount })
    }

    private fun openName(name: String) {
        pad.press("50")
        pad.onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.OtherPerson))
        pad.onIntent(AddLoanIntent.OnOtherPersonNameChange(name))
        showPad()
    }

    private fun openInterest(percent: String) {
        pad.onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.Interest))
        pad.onIntent(AddLoanIntent.OnInterestChange(percent))
        showPad()
    }

    private fun showPad() {
        composeRule.show { AddLoanScreen(vm = pad, onClose = {}, onSave = {}) }
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        showPad()
    }

    private fun endTheProcess() {
        pad = ledger.openPadAfterProcessDeath()
        recreate()
    }

    private fun saveTheName() {
        composeRule.onNodeWithText(SAVE).performClick()
        composeRule.waitForIdle()
    }

    private fun closeTheInterest() {
        composeRule.onNodeWithText("Listo").performClick()
        composeRule.waitForIdle()
    }

    private fun saveForLuis() {
        if (!pad.state.value.hasAmount) pad.press("50")
        pad.tap("Luis")
        composeRule.waitForIdle()
    }

    private fun savedLoan(): Loan = ledger.loans.written.single()
}

package com.emm.justchill.feature.loan.editloan

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.feature.loan.EditedLedger
import com.emm.justchill.feature.loan.PageRule
import com.emm.justchill.feature.loan.cursor
import com.emm.justchill.feature.loan.goBack
import com.emm.justchill.feature.loan.inOneFrame
import com.emm.justchill.feature.loan.interestField
import com.emm.justchill.feature.loan.nameField
import com.emm.justchill.feature.loan.personloans.concertTickets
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
import kotlin.test.assertNotNull

@RunWith(RobolectricTestRunner::class)
class EditLoanTypingTest {

    @get:Rule
    val composeRule: PageRule = createAndroidComposeRule<ComponentActivity>()

    private val withInterest: Loan = concertTickets.balance.run { loan.copy(interestBps = 1_000) }
    private val ledger: EditedLedger =
        EditedLedger(concertTickets.run { copy(balance = balance.copy(loan = withInterest)) })
    private var viewModel: EditLoanViewModel = ledger.openLoan()
    private val page: EditLoanPage.Editing get() = assertNotNull(viewModel.state.value.editing)
    private val stored: Loan get() = ledger.rows.loans.value.single()

    @Test
    fun `a letter typed in the frame of the button is stored`() {
        openName("Bet")

        composeRule.inOneFrame(composeRule.nameField().typing("o"), doneButton().tapping())
        save()

        assertEquals("Beto", stored.personName)
    }

    @Test
    fun `a letter typed in the frame of the done key is stored`() {
        openName("Bet")

        composeRule.inOneFrame(composeRule.nameField().typing("o"), composeRule.nameField().pressingDone())
        save()

        assertEquals("Beto", stored.personName)
    }

    @Test
    fun `the reader named in the frame of the last letter is told why they are refused`() {
        openName("T")

        composeRule.inOneFrame(composeRule.nameField().typing("ú"), composeRule.nameField().pressingDone())

        assertEquals("Tú no puedes ser la otra persona", composeRule.toldError(composeRule.nameField()))
    }

    @Test
    fun `a name brought back by undo is the one stored`() {
        openName("Beto")
        composeRule.nameField().performTextReplacement("Carla")
        composeRule.undoTyping(composeRule.nameField())
        assertEquals("Beto", composeRule.nameField().shownText())

        tapDone()
        save()

        assertEquals("Beto", stored.personName)
    }

    @Test
    fun `a name is stored as it is shown after a save that fails`() {
        openName("")
        composeRule.type(composeRule.nameField(), "Beto")
        tapDone()
        saveFailing()
        assertEquals("Beto", page.personName)

        save()

        assertEquals("Beto", stored.personName)
    }

    @Test
    fun `a name that came back after a recreation is stored as it is shown`() {
        openName("Bet")
        composeRule.type(composeRule.nameField(), "o")
        composeRule.nameField().performTextInputSelection(TextRange(1, 3))
        recreate()
        assertEquals("Beto" to TextRange(1, 3), composeRule.nameField().run { shownText() to cursor() })

        tapDone()
        save()

        assertEquals("Beto", stored.personName)
    }

    @Test
    fun `somebody offered is taken whatever the field holds`() {
        openName("ana")

        composeRule.inOneFrame(
            composeRule.nameField().typing("bel"),
            composeRule.onNode(hasText("Ana Torres") and hasAnyAncestor(isDialog())).tapping(),
        )

        assertEquals("Ana Torres" to null, page.run { personName to sheet })
    }

    @Test
    fun `every way of closing the interest keeps the digit typed in its frame`() {
        val ways: Map<String, () -> () -> Boolean> = mapOf(
            "Listo" to { doneButton().tapping() },
            "done key" to { composeRule.interestField().pressingDone() },
            "Back" to { ::goBack },
            "outside" to { composeRule.onNodeWithContentDescription("Cerrar hoja").tapping() },
        )

        val kept: Map<String, String> = ways.mapValues { [_, way: () -> () -> Boolean] ->
            openInterest("1")
            composeRule.inOneFrame(composeRule.interestField().typing("2"), way())
            page.interest.text
        }

        assertEquals(ways.mapValues { "12" }, kept)
    }

    @Test
    fun `an interest brought back by undo is the one stored`() {
        openInterest("20")
        composeRule.interestField().performTextReplacement("25")
        composeRule.undoTyping(composeRule.interestField())
        assertEquals("20", composeRule.interestField().shownText())

        tapDone()
        save()

        assertEquals(2_000, stored.interestBps)
    }

    @Test
    fun `an interest is stored as it is shown after a save that fails`() {
        openInterest("")
        composeRule.type(composeRule.interestField(), "7,5")
        tapDone()
        saveFailing()
        viewModel.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.Interest))
        composeRule.waitForIdle()
        assertEquals("7,5", composeRule.interestField().shownText())

        tapDone()
        save()

        assertEquals(750, stored.interestBps)
    }

    @Test
    fun `an interest that came back after a recreation is stored as it is shown`() {
        openInterest("")
        composeRule.type(composeRule.interestField(), "12,5")
        composeRule.interestField().performTextInputSelection(TextRange(1))
        recreate()
        assertEquals("12,5" to TextRange(1), composeRule.interestField().run { shownText() to cursor() })

        tapDone()
        save()

        assertEquals(1_250, stored.interestBps)
    }

    @Test
    fun `after the process ends the interest is shown as it is stored`() {
        openInterest("25")
        viewModel = ledger.openLoan()
        recreate()

        viewModel.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.Interest))
        composeRule.waitForIdle()

        assertEquals("10", composeRule.interestField().shownText())
    }

    @Test
    fun `an interest does not change while the debt is being saved`() {
        viewModel.note("Otra")
        openInterest("20")
        ledger.rows.gate = CompletableDeferred()
        save()

        composeRule.type(composeRule.interestField(), ".5")

        assertEquals("20", composeRule.interestField().shownText())
    }

    @Test
    fun `an interest above the limit is told beside its field`() {
        openInterest("20")

        composeRule.type(composeRule.interestField(), "0")

        assertEquals("El interés llega hasta 100%", composeRule.toldError(composeRule.interestField()))
        assertEquals("20", composeRule.interestField().shownText())
    }

    @Test
    fun `an untouched interest that the ledger changes is shown as it is stored`() {
        viewModel.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.Interest))
        showPage()

        changeInterestElsewhere()

        assertEquals("30", composeRule.interestField().shownText())
        tapDone()
        assertEquals(false, page.hasChanges)
    }

    @Test
    fun `an interest being typed stays when the ledger changes it`() {
        openInterest("20")

        changeInterestElsewhere()

        assertEquals("20", composeRule.interestField().shownText())
    }

    @Test
    fun `the cursor in an interest being typed stays when the ledger changes it`() {
        openInterest("20")
        composeRule.interestField().performTextInputSelection(TextRange(1))

        changeInterestElsewhere()

        assertEquals(TextRange(1), composeRule.interestField().cursor())
    }

    private fun changeInterestElsewhere() {
        ledger.rows.loans.value = listOf(withInterest.copy(interestBps = 3_000))
        composeRule.waitForIdle()
    }

    private fun openName(name: String) {
        viewModel.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.OtherPerson))
        viewModel.onIntent(EditLoanIntent.OtherPersonNameChanged(name))
        showPage()
    }

    private fun openInterest(percent: String) {
        viewModel.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.Interest))
        viewModel.onIntent(EditLoanIntent.InterestChanged(percent))
        showPage()
    }

    private fun showPage() {
        composeRule.show {
            val state: EditLoanUiState by viewModel.state.collectAsStateWithLifecycle()
            EditLoanScreen(state = state, onIntent = viewModel::onIntent)
        }
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        showPage()
    }

    private fun tapDone() {
        doneButton().performClick()
        composeRule.waitForIdle()
    }

    private fun save() {
        viewModel.onIntent(EditLoanIntent.SaveClicked)
        composeRule.waitForIdle()
    }

    private fun saveFailing() {
        ledger.rows.refusal = DomainException.DatabaseError(IllegalStateException("locked"), isDefect = false)
        save()
        ledger.rows.refusal = null
    }

    private fun doneButton(): SemanticsNodeInteraction = composeRule.onNode(
        hasText("Listo") and hasAnyAncestor(isDialog()),
    )
}

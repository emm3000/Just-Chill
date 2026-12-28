package com.emm.justchill.feature.loan.loans

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.FailedRead
import com.emm.justchill.feature.loan.today
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val ZERO: String = "S/\u00A00.00"

@RunWith(RobolectricTestRunner::class)
class LoansScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<LoansIntent> = mutableListOf()
    private var backClicks: Int = 0

    @Test
    fun `what is owed goes under what they owe`() {
        renderPeople(lentToAna, lentToLuis, borrowedFromRosa)

        composeRule.onNode(hasText("Te deben") and hasText("S/\u00A0365.00") and hasText("Y tú debes S/\u00A080.00"))
            .assertIsDisplayed()
    }

    @Test
    fun `owing nothing adds no line about it`() {
        renderPeople(lentToAna)

        composeRule.onNode(hasText("Te deben") and hasText("S/\u00A0245.00")).assertIsDisplayed()
        composeRule.onNodeWithText("Y tú debes", substring = true).assertDoesNotExist()
    }

    @Test
    fun `what is owed leads when nobody owes`() {
        renderPeople(borrowedFromRosa)

        composeRule.onNode(hasText("Debes") and hasText("S/\u00A080.00")).assertIsDisplayed()
        composeRule.onNodeWithText("Te deben").assertDoesNotExist()
    }

    @Test
    fun `everybody settled is never a zero`() {
        renderPeople(settledByJuan)

        composeRule.onNodeWithText("Cuentas claras").assertIsDisplayed()
        composeRule.onNodeWithText(ZERO, substring = true).assertDoesNotExist()
    }

    @Test
    fun `each list says how many people it has`() {
        renderPeople(lentToAna, lentToLuis, borrowedFromRosa)

        composeRule.onNode(hasText("Te deben") and hasText("2 personas")).assertIsDisplayed()
        composeRule.onNode(hasText("Debes") and hasText("1 persona")).assertIsDisplayed()
    }

    @Test
    fun `the same person is drawn once in each list`() {
        renderPeople(lentToAna, open("Ana Torres", LoanDirection.Borrowed, cents = 4_000L))

        composeRule.onAllNodesWithText("Ana Torres").assertCountEquals(2)
        rowSaying("te debe S/\u00A0245.00").assertIsDisplayed()
        rowSaying("le debes S/\u00A040.00").assertIsDisplayed()
    }

    @Test
    fun `pressing whoever owes opens that person`() {
        renderPeople(lentToAna)

        rowSaying("te debe S/\u00A0245.00").performClick()

        assertEquals(
            listOf<LoansIntent>(LoansIntent.PersonClicked("ana torres", "Ana Torres", LoanDirection.Lent)),
            intents,
        )
    }

    @Test
    fun `pressing somebody who finished paying opens that person`() {
        renderPeople(settledByJuan)

        composeRule.onNodeWithText("Juan").performClick()

        assertEquals(listOf<LoansIntent>(LoansIntent.PersonClicked("juan", "Juan", LoanDirection.Lent)), intents)
    }

    @Test
    fun `pressing whoever lent to the reader opens what the reader owes`() {
        renderPeople(borrowedFromRosa)

        rowSaying("le debes S/\u00A080.00").performClick()

        assertEquals(listOf<LoansIntent>(LoansIntent.PersonClicked("rosa", "Rosa", LoanDirection.Borrowed)), intents)
    }

    @Test
    fun `pressing whoever the reader finished paying opens what the reader owed`() {
        renderPeople(settled("Rosa", LoanDirection.Borrowed, decemberDay))

        composeRule.onNodeWithText("Rosa").performClick()

        assertEquals(listOf<LoansIntent>(LoansIntent.PersonClicked("rosa", "Rosa", LoanDirection.Borrowed)), intents)
    }

    @Test
    fun `TalkBack hears whose debts each row opens`() {
        renderPeople(lentToAna, borrowedFromRosa)

        assertEquals(
            listOf<String?>("Ver sus deudas", "Ver tus deudas"),
            listOf("Ana Torres", "Rosa").map { name ->
                composeRule.onNodeWithText(name).fetchSemanticsNode().config[SemanticsActions.OnClick].label
            },
        )
    }

    @Test
    fun `a debt is noted from the header`() {
        renderPeople(lentToAna)

        composeRule.onNodeWithContentDescription("Anotar una deuda").assertHasClickAction().performClick()

        assertEquals(listOf<LoansIntent>(LoansIntent.AddLoanClicked), intents)
    }

    @Test
    fun `an empty page offers to note a debt in one place`() {
        render(LoansUiState(today = today, balances = emptyList()))

        composeRule.onNodeWithContentDescription("Anotar una deuda").assertDoesNotExist()
        composeRule.onNodeWithText("Anotar una deuda").performClick()

        assertEquals(listOf<LoansIntent>(LoansIntent.AddLoanClicked), intents)
    }

    @Test
    fun `a page that could not be read shows no figure`() {
        render(LoansUiState(today = today, failedRead = FailedRead.Stopped))

        composeRule.onNodeWithText("No pudimos leer tus deudas").assertIsDisplayed()
        composeRule.onNodeWithText("S/", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a page that could not be read can be tried again`() {
        render(LoansUiState(today = today, failedRead = FailedRead.Stopped))

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<LoansIntent>(LoansIntent.RetryClicked), intents)
    }

    @Test
    fun `people read before a failure stay under its notice`() {
        render(LoansUiState(today = today, balances = listOf(lentToAna), failedRead = FailedRead.Stopped))

        composeRule.onNodeWithText("No pudimos volver a leer tus deudas.").assertIsDisplayed()
        rowSaying("te debe S/\u00A0245.00").assertIsDisplayed()
    }

    @Test
    fun `the notice can be tried again`() {
        render(LoansUiState(today = today, balances = listOf(lentToAna), failedRead = FailedRead.Stopped))

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<LoansIntent>(LoansIntent.RetryClicked), intents)
    }

    @Test
    fun `the notice is busy while it tries again`() {
        render(LoansUiState(today = today, balances = listOf(lentToAna), failedRead = FailedRead.Retrying))

        composeRule.onNodeWithText("Reintentar").assertIsNotEnabled()
    }

    @Test
    fun `people read without a failure have no notice`() {
        renderPeople(lentToAna)

        composeRule.onNodeWithText("Ana Torres").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").assertDoesNotExist()
    }

    @Test
    fun `every page has its way back`() {
        render(LoansUiState(today = today))

        composeRule.onNodeWithContentDescription("Volver").performClick()

        assertEquals(1, backClicks)
    }

    private fun rowSaying(words: String): SemanticsNodeInteraction =
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text) and hasContentDescription(words))

    private fun renderPeople(vararg balances: DirectedPersonBalance) {
        render(LoansUiState(today = today, balances = balances.toList()))
    }

    private fun render(state: LoansUiState) {
        composeRule.setContent {
            EmmTheme { LoansScreen(state = state, onIntent = { intents += it }, onBack = { backClicks++ }) }
        }
    }
}

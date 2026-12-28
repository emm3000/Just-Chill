package com.emm.justchill.feature.loan.personloans

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.FailedRead
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class PersonLoansScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<PersonLoansIntent> = mutableListOf()
    private var backClicks: Int = 0

    @Test
    fun `what they owe is one sentence`() {
        render(personState(concertTickets, birthdayLunch))

        composeRule.onNode(
            hasText("Te debe") and hasText("S/\u00A0245.00") and
                hasText("Ya te dio S/\u00A055.00 de S/\u00A0300.00"),
        ).assertIsDisplayed()
    }

    @Test
    fun `whoever owes is asked for the money`() {
        render(personState(concertTickets))

        composeRule.onNodeWithText("Pedirle la plata").performClick()

        assertEquals(listOf<PersonLoansIntent>(PersonLoansIntent.PaymentRequestClicked), intents)
    }

    @Test
    fun `what they paid is noted`() {
        render(personState(concertTickets))

        composeRule.onNodeWithText("Me pagó").performClick()

        assertEquals(listOf<PersonLoansIntent>(PersonLoansIntent.PaymentClicked), intents)
    }

    @Test
    fun `what the reader paid is noted`() {
        renderBorrowed(airportTaxi)

        composeRule.onNodeWithText("Ya le pagué").performClick()

        assertEquals(listOf<PersonLoansIntent>(PersonLoansIntent.PaymentClicked), intents)
    }

    @Test
    fun `what the reader owes has nobody to ask`() {
        renderBorrowed(airportTaxi)

        composeRule.onNodeWithText("Le debes").assertIsDisplayed()
        composeRule.onNodeWithText("Pedirle la plata").assertDoesNotExist()
    }

    @Test
    fun `a settled direction has no buttons`() {
        render(personState(paidSneakers))

        composeRule.onNodeWithText("Terminó de pagarte").assertIsDisplayed()
        composeRule.onNodeWithText("Pedirle la plata").assertDoesNotExist()
        composeRule.onNodeWithText("Me pagó").assertDoesNotExist()
    }

    @Test
    fun `what the reader finished paying is said to the reader`() {
        renderBorrowed(borrowed("back", 4_000L, november(1), payments = listOf(4_000L to november(3))))

        composeRule.onNode(
            hasText("Terminaste de pagarle") and hasText("El 3 de noviembre. Fueron S/\u00A040.00 en total."),
        ).assertIsDisplayed()
    }

    @Test
    fun `the row to the other direction is pressed`() {
        render(personState(concertTickets, airportTaxi))

        composeRule.onNode(hasText("También le debes") and hasClickAction()).performClick()

        assertEquals(listOf<PersonLoansIntent>(PersonLoansIntent.OtherDirectionClicked), intents)
    }

    @Test
    fun `each row opens what it tells`() {
        render(personState(concertTickets, birthdayLunch))

        composeRule.onNodeWithText("Te pagó").performClick()
        composeRule.onNodeWithText("Almuerzo de cumpleaños").performClick()

        assertEquals(
            listOf<LoanRecord>(LoanRecord.Payment(LoanPaymentId("concert-0")), LoanRecord.Debt(LoanId("lunch")))
                .map { PersonLoansIntent.RecordClicked(it) },
            intents.toList(),
        )
    }

    @Test
    fun `TalkBack hears what a debt was before its amount`() {
        render(personState(birthdayLunch))

        composeRule.onNode(hasText("Almuerzo de cumpleaños") and hasContentDescription("le prestaste S/\u00A0120.00"))
            .assertIsDisplayed()
    }

    @Test
    fun `the last of hundreds of payments is reached`() {
        val payments: List<Pair<Long, LocalDate>> = List(300) { 1L to december(20) }
        render(personState(lent("long", 90_000L, november(1), note = "La primera", payments = payments)))

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("La primera"))

        composeRule.onNodeWithText("La primera").assertIsDisplayed()
    }

    @Test
    fun `a person left without debts is told so`() {
        render(personState())

        composeRule.onNodeWithText("No te debe nada").assertIsDisplayed()
        composeRule.onNodeWithText("Ana Torres").assertIsDisplayed()
    }

    @Test
    fun `a direction left without debts still leads to the other one`() {
        render(personState(airportTaxi))

        composeRule.onNodeWithText("No te debe nada", substring = true).assertIsDisplayed()
        composeRule.onNode(hasText("Le debes") and hasClickAction()).assertIsDisplayed()
        composeRule.onNodeWithText("Lo que pasó").assertDoesNotExist()
    }

    @Test
    fun `a page that could not be read shows no figure`() {
        render(personState(failedRead = FailedRead.Stopped).copy(loans = null))

        composeRule.onNodeWithText("No pudimos leer estas deudas").assertIsDisplayed()
        composeRule.onNodeWithText("S/", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a page that could not be read can be tried again`() {
        render(personState(failedRead = FailedRead.Stopped).copy(loans = null))

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<PersonLoansIntent>(PersonLoansIntent.RetryClicked), intents)
    }

    @Test
    fun `debts read before a failure stay under its notice`() {
        render(personState(concertTickets, failedRead = FailedRead.Stopped))

        composeRule.onNodeWithText("No pudimos volver a leer estas deudas.").assertIsDisplayed()
        composeRule.onNodeWithText("S/\u00A0125.00").assertIsDisplayed()
    }

    @Test
    fun `an amount that may be old cannot be asked for`() {
        render(personState(concertTickets, failedRead = FailedRead.Stopped))

        composeRule.onNodeWithText("Pedirle la plata").assertIsNotEnabled()
        composeRule.onNodeWithText("Me pagó").assertIsEnabled()
    }

    @Test
    fun `every page has its way back`() {
        render(personState().copy(loans = null))

        composeRule.onNodeWithContentDescription("Volver").performClick()

        assertEquals(1, backClicks)
    }

    private fun renderBorrowed(vararg loans: LoanWithPayments) {
        render(personState(*loans, direction = LoanDirection.Borrowed))
    }

    private fun render(state: PersonLoansUiState) {
        composeRule.setContent {
            EmmTheme { PersonLoansScreen(state = state, onIntent = { intents += it }, onBack = { backClicks++ }) }
        }
    }
}

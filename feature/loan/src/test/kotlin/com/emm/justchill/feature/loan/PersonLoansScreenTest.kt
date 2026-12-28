package com.emm.justchill.feature.loan

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class PersonLoansScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var backClicks: Int = 0
    private val recordedIntents: MutableList<PersonLoansIntent> = mutableListOf()

    private val owingPerson: PersonLoansUiState = PersonLoansUiState(
        personName = "Ana",
        isLoaded = true,
        totals = listOf(LoanBalance(loan = unpaidLoan, paidSoFar = Money.Zero)).personTotals(),
    )

    private val settledPerson: PersonLoansUiState = owingPerson.copy(
        totals = listOf(LoanBalance(loan = unpaidLoan, paidSoFar = unpaidLoan.totalDue)).personTotals(),
    )

    @Test
    fun `an unread page keeps the person's name`() {
        renderPerson(PersonLoansUiState(personName = "Ana"))

        composeRule.onNodeWithText("Ana").assertIsDisplayed()
    }

    @Test
    fun `an unread page keeps its way back`() {
        renderPerson(PersonLoansUiState(personName = "Ana"))

        composeRule.onNodeWithContentDescription("Volver").performClick()

        assertEquals(1, backClicks)
    }

    @Test
    fun `an unread page never says the person has no loans`() {
        renderPerson(PersonLoansUiState(personName = "Ana"))

        composeRule.onNodeWithText("Ana").assertIsDisplayed()
        composeRule.onNodeWithText("Sin préstamos con", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a person read as having no loans says so by name`() {
        renderPerson(PersonLoansUiState(personName = "Ana", isLoaded = true))

        composeRule.onNodeWithText("Sin préstamos con Ana").assertIsDisplayed()
    }

    @Test
    fun `clicking the message action records the payment request intent`() {
        renderPerson(owingPerson)

        composeRule.onNodeWithContentDescription(REQUEST_ACTION).performClick()

        assertEquals(PersonLoansIntent.OnPaymentRequestClick, recordedIntents.single())
    }

    @Test
    fun `a settled person draws no message action`() {
        renderPerson(settledPerson)

        composeRule.onNodeWithText("Liquidado").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(REQUEST_ACTION).assertDoesNotExist()
    }

    @Test
    fun `an outdated person announces the message action as a disabled button`() {
        renderPerson(owingPerson.copy(hasReadFailed = true))

        composeRule.onNodeWithContentDescription(REQUEST_ACTION).assertHasClickAction().assertIsNotEnabled()
    }

    private fun renderPerson(state: PersonLoansUiState) {
        composeRule.setContent {
            EmmTheme {
                PersonLoansScreen(
                    state = state,
                    onIntent = { intent -> recordedIntents.add(intent) },
                    onBack = { backClicks += 1 },
                )
            }
        }
    }

    @Test
    fun `a page that could not be read says so`() {
        renderPerson(PersonLoansUiState(personName = "Ana", hasReadFailed = true))

        composeRule.onNodeWithText(
            "No pudimos leer los préstamos de esta persona: regresa y entra otra vez.",
        ).assertIsDisplayed()
    }

    @Test
    fun `a page still being read says nothing failed`() {
        renderPerson(PersonLoansUiState(personName = "Ana"))

        composeRule.onNodeWithText("Ana").assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos leer", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a page that kept its data never says it could not be read`() {
        renderPerson(PersonLoansUiState(personName = "Ana", isLoaded = true, hasReadFailed = true))

        composeRule.onNodeWithText("Sin préstamos con Ana").assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos leer", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a page that kept its data after a failed read says the last changes may be missing`() {
        renderPerson(PersonLoansUiState(personName = "Ana", isLoaded = true, hasReadFailed = true))

        composeRule.onNodeWithText(OUTDATED_NOTICE).assertIsDisplayed()
    }

    @Test
    fun `a page read without failure says nothing is missing`() {
        renderPerson(PersonLoansUiState(personName = "Ana", isLoaded = true))

        composeRule.onNodeWithText("Sin préstamos con Ana").assertIsDisplayed()
        composeRule.onNodeWithText(OUTDATED_NOTICE).assertDoesNotExist()
    }

    @Test
    fun `a page that could not be read never says its changes may be missing`() {
        renderPerson(PersonLoansUiState(personName = "Ana", hasReadFailed = true))

        composeRule.onNodeWithText("No pudimos leer", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(OUTDATED_NOTICE).assertDoesNotExist()
    }
}

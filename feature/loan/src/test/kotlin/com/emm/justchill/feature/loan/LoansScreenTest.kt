package com.emm.justchill.feature.loan

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.presentation.loan.PersonBalanceUi
import com.emm.justchill.core.presentation.loan.PersonRemainingTone
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val OUTDATED: String = "Tus últimos cambios pueden no verse aquí: regresa y entra otra vez."

@RunWith(RobolectricTestRunner::class)
class LoansScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val recordedIntents: MutableList<LoansIntent> = mutableListOf()

    private var backClicks: Int = 0

    private val owingPerson: PersonBalanceUi = PersonBalanceUi(
        personKey = "ana",
        personName = "Ana",
        remaining = "+S/ 250.00",
        isSettled = false,
        tone = PersonRemainingTone.Positive,
    )

    private val settledPerson: PersonBalanceUi = PersonBalanceUi(
        personKey = "luis",
        personName = "Luis",
        remaining = "S/ 0.00",
        isSettled = true,
        tone = PersonRemainingTone.Muted,
    )

    @Test
    fun `a person who owes is one item that says so before the amount`() {
        renderLoans(owingPerson)

        composeRule.onNodeWithContentDescription("Ana, te debe +S/ 250.00").assertHasClickAction()
        composeRule.onNodeWithText("Ana").assertDoesNotExist()
    }

    @Test
    fun `a settled person is spoken as settled`() {
        renderLoans(settledPerson)

        composeRule.onNodeWithContentDescription("Luis, liquidado, S/ 0.00").assertHasClickAction()
    }

    @Test
    fun `a tap on a person opens that person`() {
        renderLoans(owingPerson)

        composeRule.onNodeWithContentDescription("Ana, te debe +S/ 250.00").performClick()

        assertEquals(LoansIntent.OnPersonClick("ana", "Ana"), recordedIntents.single())
    }

    private fun renderLoans(person: PersonBalanceUi) {
        renderState(LoansUiState(isLoaded = true, people = listOf(person)))
    }

    private fun renderState(state: LoansUiState) {
        composeRule.setContent {
            EmmTheme {
                LoansScreen(
                    state = state,
                    onIntent = { intent -> recordedIntents.add(intent) },
                    onBack = { backClicks += 1 },
                )
            }
        }
    }

    @Test
    fun `an unread page keeps its title`() {
        renderState(LoansUiState())

        composeRule.onNodeWithText("Préstamos").assertIsDisplayed()
    }

    @Test
    fun `an unread page keeps its way back`() {
        renderState(LoansUiState())

        composeRule.onNodeWithContentDescription("Volver").performClick()

        assertEquals(1, backClicks)
    }

    @Test
    fun `an unread page never says there are no loans`() {
        renderState(LoansUiState())

        composeRule.onNodeWithText("Préstamos").assertIsDisplayed()
        composeRule.onNodeWithText("Aún sin préstamos").assertDoesNotExist()
    }

    @Test
    fun `a ledger read as empty says so`() {
        renderState(LoansUiState(isLoaded = true))

        composeRule.onNodeWithText("Aún sin préstamos").assertIsDisplayed()
    }

    @Test
    fun `a page that could not be read says so`() {
        renderState(LoansUiState(hasReadFailed = true))

        composeRule.onNodeWithText("No pudimos leer tus préstamos: regresa y entra otra vez.").assertIsDisplayed()
    }

    @Test
    fun `a page still being read says nothing failed`() {
        renderState(LoansUiState())

        composeRule.onNodeWithText("Préstamos").assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos leer", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a page that kept its data never says it could not be read`() {
        renderState(LoansUiState(isLoaded = true, hasReadFailed = true, people = listOf(owingPerson)))

        composeRule.onNodeWithContentDescription("Ana, te debe +S/ 250.00").assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos leer", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a page that kept its data after a failed read says the last changes may be missing`() {
        renderState(LoansUiState(isLoaded = true, hasReadFailed = true, people = listOf(owingPerson)))

        composeRule.onNodeWithText(OUTDATED).assertIsDisplayed()
    }

    @Test
    fun `a page read without failure says nothing is missing`() {
        renderLoans(owingPerson)

        composeRule.onNodeWithContentDescription("Ana, te debe +S/ 250.00").assertIsDisplayed()
        composeRule.onNodeWithText(OUTDATED).assertDoesNotExist()
    }

    @Test
    fun `a page that could not be read never says its changes may be missing`() {
        renderState(LoansUiState(hasReadFailed = true))

        composeRule.onNodeWithText("No pudimos leer", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(OUTDATED).assertDoesNotExist()
    }
}

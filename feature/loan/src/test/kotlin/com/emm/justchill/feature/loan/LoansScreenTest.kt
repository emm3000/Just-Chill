package com.emm.justchill.feature.loan

import androidx.compose.ui.test.assertHasClickAction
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

@RunWith(RobolectricTestRunner::class)
class LoansScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val recordedIntents: MutableList<LoansIntent> = mutableListOf()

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

        assertEquals(LoansIntent.OnPersonClick("ana"), recordedIntents.single())
    }

    private fun renderLoans(person: PersonBalanceUi) {
        composeRule.setContent {
            EmmTheme {
                LoansScreen(
                    state = LoansUiState(people = listOf(person)),
                    onIntent = { intent -> recordedIntents.add(intent) },
                    onBack = {},
                )
            }
        }
    }
}

package com.emm.justchill.feature.account

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AccountsScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val december: YearMonth = YearMonth(2026, Month.DECEMBER)
    private val decemberFigures: AccountsUiState = AccountsUiState(
        month = december,
        monthSpent = "S/ 1,284.50",
        monthIncome = "S/ 3,200.00",
        monthNet = "+S/ 1,915.50",
        monthNetIsPositive = true,
    )
    private var loanVisits: Int = 0

    @Test
    fun `the net names its month`() {
        render(decemberFigures)

        composeRule.onNodeWithText("Neto de diciembre").assertTextEquals("Neto de diciembre", "+S/ 1,915.50")
    }

    @Test
    fun `what was spent in the month is a property of the page`() {
        render(decemberFigures)

        composeRule.onNodeWithText("Gastado").assertTextEquals("Gastado", "S/ 1,284.50")
    }

    @Test
    fun `what was earned in the month is a property of the page`() {
        render(decemberFigures)

        composeRule.onNodeWithText("Ingresado").assertTextEquals("Ingresado", "S/ 3,200.00")
    }

    @Test
    fun `an empty ledger still leads to the loans`() {
        render(AccountsUiState(month = december))

        composeRule.onNode(hasText("Te deben") and hasClickAction())
            .assert(
                SemanticsMatcher("says Ver préstamos") { node ->
                    node.config[SemanticsActions.OnClick].label == "Ver préstamos"
                },
            )
            .performClick()

        composeRule.runOnIdle { assertEquals(1, loanVisits) }
    }

    private fun render(state: AccountsUiState) {
        composeRule.setContent {
            EmmTheme {
                AccountsScreen(
                    state = state,
                    onIntent = {},
                    addAccount = {},
                    navigateToLoans = { loanVisits++ },
                )
            }
        }
    }
}

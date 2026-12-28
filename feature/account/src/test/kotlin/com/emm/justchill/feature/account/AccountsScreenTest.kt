package com.emm.justchill.feature.account

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val RETURN_TO_THE_TAB: String = ": cambia de pestaña y vuelve para intentarlo de nuevo."

@RunWith(RobolectricTestRunner::class)
class AccountsScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val december: YearMonth = YearMonth(2026, Month.DECEMBER)
    private val decemberFigures: AccountsUiState = AccountsUiState(
        month = december,
        isLoaded = true,
        monthSpent = "S/ 1,284.50",
        monthIncome = "S/ 3,200.00",
        monthNet = "+S/ 1,915.50",
        monthNetIsPositive = true,
    )
    private val emptyLedger: AccountsUiState =
        AccountsUiState(month = december, isLoaded = true, loans = LoansTotalUi(isLoaded = true))
    private val failedPage: AccountsUiState = AccountsUiState(month = december, hasReadFailed = true)
    private val loadedPage: AccountsUiState = AccountsUiState(
        month = december,
        isLoaded = true,
        accounts = listOf(
            AccountMonthUi(
                account = Account(accountId = AccountId("acc-1"), name = "BCP", type = AccountType.Bank),
                movementCount = 0,
                net = "S/ 0.00",
                netIsPositive = false,
            ),
        ),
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
        render(emptyLedger)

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

    @Test
    fun `an unread page keeps its title`() {
        render(AccountsUiState(month = december))

        composeRule.onNodeWithText("Cuentas").assertIsDisplayed()
    }

    @Test
    fun `an unread page still offers a new account`() {
        render(AccountsUiState(month = december))

        composeRule.onNodeWithText("Nueva").assertIsDisplayed().assertHasClickAction()
    }

    @Test
    fun `the loans wait for the month, so they never jump down the page`() {
        render(AccountsUiState(month = december, loans = LoansTotalUi(isLoaded = true)))

        composeRule.onNodeWithText("Cuentas").assertIsDisplayed()
        composeRule.onNodeWithText("Te deben").assertDoesNotExist()
    }

    @Test
    fun `a page that could not be read still leads to the loans`() {
        render(failedPage)

        composeRule.onNode(hasText("Te deben") and hasClickAction()).assertIsDisplayed().performClick()

        composeRule.runOnIdle { assertEquals(1, loanVisits) }
    }

    @Test
    fun `a page that could not be read claims nothing about the ledger`() {
        render(failedPage)

        composeRule.onNodeWithText("Cuentas").assertIsDisplayed()
        val claims: List<String> = listOf(
            "Aún sin cuentas",
            "Crear cuenta",
            "Nadie te debe",
            "Gastado",
            "Neto de",
            "S/",
        )
        claims.forEach { claim: String ->
            composeRule.onAllNodesWithText(claim, substring = true).assertCountEquals(0)
        }
    }

    @Test
    fun `an unread page never says there are no accounts`() {
        render(AccountsUiState(month = december))

        composeRule.onNodeWithText("Cuentas").assertIsDisplayed()
        composeRule.onNodeWithText("Aún sin cuentas").assertDoesNotExist()
    }

    @Test
    fun `a ledger read as empty says so`() {
        render(emptyLedger)

        listOf("Aún sin cuentas", "Crear cuenta", "Nadie te debe").forEach { claim: String ->
            composeRule.onNodeWithText(claim).assertIsDisplayed()
        }
    }

    @Test
    fun `a loaded month scopes each account to this month`() {
        render(loadedPage)

        composeRule.onNodeWithContentDescription("BCP, Sin movimientos, Neto este mes S/ 0.00").assertIsDisplayed()
    }

    @Test
    fun `a month kept after a failed read is named on each account`() {
        render(loadedPage.copy(hasReadFailed = true))

        composeRule.onNodeWithContentDescription("BCP, Sin movimientos, Neto de diciembre S/ 0.00").assertIsDisplayed()
    }

    @Test
    fun `loans that were not read claim nothing beside a loaded month`() {
        render(emptyLedger.copy(loans = LoansTotalUi()))

        composeRule.onNodeWithText("Te deben").assertIsDisplayed()
        composeRule.onNodeWithText("Aún sin cuentas").assertIsDisplayed()
        composeRule.onNodeWithText("Nadie te debe").assertDoesNotExist()
    }

    @Test
    fun `loans that were read are shown beside a month that could not be read`() {
        val oneDebtor: LoansTotalUi = LoansTotalUi(isLoaded = true, totalOwed = "+S/ 500.00", people = listOf("Carlos"))
        render(failedPage.copy(loans = oneDebtor))

        composeRule.onNodeWithText("Te deben").assertTextEquals("Te deben", "+S/ 500.00", "1 persona · Carlos")
        composeRule.onNodeWithText("Aún sin cuentas").assertDoesNotExist()
    }

    @Test
    fun `a page whose two parts failed names both in one sentence`() {
        render(failedPage.copy(loans = LoansTotalUi(hasReadFailed = true)))

        composeRule.onNodeWithText("No pudimos leer tus cuentas ni tus préstamos$RETURN_TO_THE_TAB").assertIsDisplayed()
        composeRule.onAllNodesWithText("No pudimos leer", substring = true).assertCountEquals(1)
    }

    @Test
    fun `a month that could not be read blames only the accounts`() {
        render(failedPage.copy(loans = LoansTotalUi(isLoaded = true)))

        composeRule.onNodeWithText("No pudimos leer tus cuentas$RETURN_TO_THE_TAB").assertIsDisplayed()
        composeRule.onAllNodesWithText("No pudimos leer", substring = true).assertCountEquals(1)
    }

    @Test
    fun `loans that could not be read say so in their own row beside a loaded month`() {
        render(loadedPage.copy(loans = LoansTotalUi(hasReadFailed = true)))

        composeRule.onNodeWithText("Te deben")
            .assertIsDisplayed()
            .assertTextEquals("Te deben", "No pudimos leer tus préstamos$RETURN_TO_THE_TAB")
        composeRule.onAllNodesWithText("No pudimos leer", substring = true).assertCountEquals(1)
    }

    @Test
    fun `a page still being read says nothing failed`() {
        render(AccountsUiState(month = december, loans = LoansTotalUi(hasReadFailed = true)))

        composeRule.onNodeWithText("Cuentas").assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos leer", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a page that kept its data never says it could not be read`() {
        render(loadedPage.copy(hasReadFailed = true, loans = LoansTotalUi(isLoaded = true, hasReadFailed = true)))

        composeRule.onNodeWithText("Por cuenta").assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos leer", substring = true).assertDoesNotExist()
    }
}

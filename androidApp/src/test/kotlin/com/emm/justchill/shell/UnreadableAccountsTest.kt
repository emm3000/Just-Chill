package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.testing.RecoveringRead
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val UNREADABLE: String = "No pudimos leer tu data"
private const val LONGER_THAN_THE_RETRIES_MILLIS: Long = 10_000L

@RunWith(RobolectricTestRunner::class)
class UnreadableAccountsTest {

    private val accounts: RecoveringRead<List<Account>> =
        RecoveringRead(listOf(Account(accountId = AccountId("acc-1"), name = "BCP", type = AccountType.Bank)))
    private val balances: RecoveringRead<List<PersonBalance>> =
        RecoveringRead(listOf(PersonBalance(personKey = "ana", personName = "Ana", remaining = Money(20_000L))))

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<AccountRepository> { RecoveringAccountRepository(accounts) }
            factory<LoanRepository> { RecoveringLoanRepository(balances) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `coming back to the tab reads what could not be read`() {
        failToReadCuentas()
        composeRule.tab("Movimientos").performClick()

        letTheReadsSucceed()
        composeRule.tab("Cuentas").performClick()

        composeRule.waitUntilDrawn(hasContentDescription("BCP, Sin movimientos", substring = true))
        composeRule.onNodeWithContentDescription("BCP, Sin movimientos", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("1 persona · Ana").assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos leer tus", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a read error held under another screen is not repeated once the page is read`() {
        failToReadCuentas()
        composeRule.onNodeWithText("Nueva").performClick()
        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()

        letTheReadsSucceed()
        composeRule.onNodeWithContentDescription("Volver").performClick()

        composeRule.waitUntilDrawn(hasContentDescription("BCP, Sin movimientos", substring = true))
        composeRule.onNodeWithContentDescription("BCP, Sin movimientos", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()
    }

    private fun failToReadCuentas() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.tab("Cuentas").performClick()
        composeRule.waitUntil(timeoutMillis = LONGER_THAN_THE_RETRIES_MILLIS) {
            composeRule.onAllNodesWithText(UNREADABLE).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("No pudimos leer tus cuentas ni tus préstamos", substring = true)
            .assertIsDisplayed()
    }

    private fun letTheReadsSucceed() {
        accounts.isReadable = true
        balances.isReadable = true
    }
}

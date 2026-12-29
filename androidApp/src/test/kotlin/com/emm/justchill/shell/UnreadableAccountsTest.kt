package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.testing.RecoveringRead
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val UNREADABLE: String = "No pudimos leer con qué pagas"
private const val LONGER_THAN_THE_RETRIES_MILLIS: Long = 10_000L

@RunWith(RobolectricTestRunner::class)
class UnreadableAccountsTest {

    private val accounts: RecoveringRead<List<Account>> =
        RecoveringRead(listOf(Account(accountId = AccountId("acc-1"), name = "BCP", type = AccountType.Bank)))

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module { factory<AccountRepository> { RecoveringAccountRepository(accounts) } },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `coming back to the page reads what could not be read`() {
        failToReadCuentas()
        composeRule.onNodeWithContentDescription("Volver").performClick()

        accounts.isReadable = true
        composeRule.onNodeWithText("Con qué pagas").performClick()

        assertTheAccountIsRead()
    }

    @Test
    fun `a retry reads what could not be read`() {
        failToReadCuentas()

        accounts.isReadable = true
        composeRule.onNodeWithText("Reintentar").performClick()

        assertTheAccountIsRead()
    }

    private fun failToReadCuentas() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openAjustes()
        composeRule.onNodeWithText("Con qué pagas").performClick()
        composeRule.waitUntil(timeoutMillis = LONGER_THAN_THE_RETRIES_MILLIS) {
            composeRule.onAllNodesWithText(UNREADABLE).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertTheAccountIsRead() {
        composeRule.waitUntilDrawn(hasText("Sin movimientos"))
        composeRule.onNodeWithText("BCP").assertIsDisplayed()
        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()
    }
}

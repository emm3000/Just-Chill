package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.loan.LoanRepository
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val LONGER_THAN_THE_RETRIES_MILLIS: Long = 10_000L

@RunWith(RobolectricTestRunner::class)
class UnreadableLoansTest {

    @get:Rule(order = 0)
    val host = AppHostRule(overrides = module { factory<LoanRepository> { UnreadablePersonLoanRepository() } })

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a person's page that cannot be read still names the person`() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.tab("Cuentas").performClick()
        composeRule.onNode(hasText("Te deben") and hasClickAction()).performClick()

        composeRule.onNodeWithContentDescription("Ana, te debe", substring = true).performClick()

        composeRule.waitUntil(timeoutMillis = LONGER_THAN_THE_RETRIES_MILLIS) {
            composeRule.onAllNodesWithText("No pudimos leer tu data").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Ana").assertIsDisplayed()
    }
}

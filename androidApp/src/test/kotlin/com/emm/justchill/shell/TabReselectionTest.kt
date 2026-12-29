package com.emm.justchill.shell

import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val SHORT_WINDOW: Dp = 420.dp
private const val ROWS: Int = 12

@RunWith(RobolectricTestRunner::class)
class TabReselectionTest {

    @get:Rule(order = 0)
    val host = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val isScrollable: SemanticsMatcher =
        SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)

    @Before
    fun fillEveryTabPastTheWindow(): Unit = runBlocking {
        repeat(ROWS) { row ->
            val account = AccountUpsert(AccountId("account-$row"), "Cuenta $row")
            host.get<AccountRepository>().create(account)
            host.get<TransactionRepository>().create(
                TransactionId("movement-$row"),
                TransactionInsert(
                    type = TransactionType.Spend,
                    amount = Money(1_000L),
                    description = "Menú",
                    categoryId = null,
                    occurredAt = LocalDateTime(2026, Month.AUGUST, row + 1, 13, 0),
                    accountId = account.accountId,
                ),
            )
            val _: Loan = host.get<CreateLoanUseCase>()(
                LoanId("loan-$row"),
                LoanInsert(
                    direction = LoanDirection.Lent,
                    personName = "Ana $row",
                    principal = Money(1_000L),
                    interestBps = 0,
                    note = "",
                    lentAt = LocalDateTime(2026, Month.AUGUST, 1, 9, 0),
                ),
            )
        }
    }

    @Test
    fun `a tap on Inicio while it is open scrolls it to the top`() = scrollsToTheTop("Inicio")

    @Test
    fun `a tap on Resumen while it is open scrolls it to the top`() = scrollsToTheTop("Resumen")

    @Test
    fun `a tap on Deudas while it is open scrolls it to the top`() = scrollsToTheTop("Deudas")

    private fun scrollsToTheTop(tab: String) {
        composeRule.setContent {
            KoinIsolatedContext(host.app) { AppNavHost(Modifier.requiredHeight(SHORT_WINDOW)) }
        }
        if (tab != "Inicio") composeRule.tab(tab).performClick()
        composeRule.waitUntilDrawn(isScrollable)
        composeRule.waitUntil(HOST_WAIT_MILLIS) { scrollRange() > 0f }
        scrollable().performTouchInput { swipeUp() }
        assertTrue(scrolled() > 0f, "$tab did not scroll, so this proves nothing")

        composeRule.tab(tab).performClick()

        assertEquals(0f, scrolled())
    }

    private fun scrollable(): SemanticsNodeInteraction = composeRule.onNode(isScrollable)

    private fun scrollRange(): Float =
        scrollable().fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].maxValue()

    private fun scrolled(): Float =
        scrollable().fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
}

package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import kotlinx.coroutines.flow.first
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

@RunWith(RobolectricTestRunner::class)
class SplitSpendJourneyTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val accountId: AccountId = AccountId("yape")
    private val lunchId: TransactionId = TransactionId("lunch")
    private val lunchTime: LocalDateTime = LocalDateTime(2026, Month.AUGUST, 14, 13, 0)

    @Before
    fun openTheSplitOfTheLunch() {
        runBlocking { saveTheLunch() }
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        val lunch: SemanticsMatcher = hasContentDescription("Almuerzo,", substring = true)
        waitFor(lunch)
        composeRule.onNode(lunch).performClick()
        val split: SemanticsMatcher = hasText("Pagué por todos") and hasClickAction()
        waitFor(split)
        composeRule.onNode(split).performScrollTo().performClick()
        waitFor(hasSetTextAction() and hasContentDescription("Nombre de la persona"))
    }

    @Test
    fun `a confirmed split lands on Movimientos with the reader's share`() {
        splitWithAna()

        waitFor(hasText("Tu gasto quedó en ${CURRENCY_PREFIX}40.00 y anoté 1 préstamo"))
        composeRule.tab("Movimientos").assertIsDisplayed()
        waitFor(
            hasContentDescription("Almuerzo,", substring = true) and hasContentDescription("40.00", substring = true),
        )
    }

    @Test
    fun `a confirmed split lends the other share`() {
        splitWithAna()

        val lent: Loan = runBlocking {
            host.get<LoanRepository>().loansWithBalance("ana").first(List<LoanBalance>::isNotEmpty)
        }.single().loan
        assertEquals(Money(4_000L), lent.totalDue)
        assertEquals("Almuerzo", lent.note)
        assertEquals(lunchTime, lent.lentAt)
    }

    @Test
    fun `back from the split changes nothing`() {
        composeRule.onNode(hasSetTextAction()).performTextInput("Ana")
        composeRule.onNode(hasSetTextAction()).performImeAction()

        composeRule.onNode(hasContentDescription("Volver")).performClick()

        waitFor(hasText("Editar gasto"))
        val stored: Money? = runBlocking { host.get<TransactionRepository>().find(lunchId)?.amount }
        assertEquals(Money(8_000L), stored)
        assertEquals(emptyList(), runBlocking { host.get<LoanRepository>().balancesByPerson().first() })
    }

    private fun splitWithAna() {
        composeRule.onNode(hasSetTextAction()).performTextInput("Ana")
        composeRule.onNode(hasSetTextAction()).performImeAction()
        composeRule.onNode(hasText("Repartir el gasto") and hasClickAction()).performClick()
    }

    private fun waitFor(node: SemanticsMatcher) {
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(node).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private suspend fun saveTheLunch() {
        host.get<AccountRepository>().create(AccountUpsert(accountId, "Yape"))
        host.get<TransactionRepository>().create(
            TransactionInsert(
                id = lunchId,
                type = TransactionType.Spend,
                amount = Money(8_000L),
                description = "Almuerzo",
                categoryId = null,
                occurredAt = lunchTime,
                accountId = accountId,
            ),
        )
    }
}

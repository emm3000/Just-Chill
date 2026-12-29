package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionUpdate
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
    private val splitMessage: SemanticsMatcher =
        hasText("Repartiste ${CURRENCY_PREFIX}80.00. Te deben ${CURRENCY_PREFIX}40.00")
    private val readersShare: SemanticsMatcher =
        movementRow("Almuerzo") and hasContentDescription("Gasto ${CURRENCY_PREFIX}40.00")
    private val lunchTime: LocalDateTime = LocalDateTime(2026, Month.AUGUST, 14, 13, 0)

    @Before
    fun openTheSplitOfTheLunch() {
        runBlocking { saveTheLunch() }
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openFromInicio("Almuerzo")
        composeRule.openTheSplit()
    }

    @Test
    fun `a confirmed split lands on Inicio with the reader's share`() {
        composeRule.splitWith("Ana")

        waitFor(splitMessage)
        composeRule.tab("Inicio").assertIsDisplayed()
        composeRule.waitUntilOnInicio("Almuerzo")
        waitFor(readersShare)
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(readersShare)
        composeRule.onNode(readersShare).assertIsDisplayed()
    }

    @Test
    fun `a confirmed split lends the other share`() {
        composeRule.splitWith("Ana")
        waitFor(splitMessage)

        val lent: Loan = runBlocking { host.get<LoanRepository>().loansWithBalance("ana").first() }.single().loan
        assertEquals(Money(4_000L), lent.totalDue)
        assertEquals("Almuerzo", lent.note)
        assertEquals(lunchTime, lent.lentAt)
    }

    @Test
    fun `a double tap on the save writes one split`() {
        listOf(16L, 100L, 180L).forEachIndexed { round: Int, gapMillis: Long ->
            if (round > 0) reopenTheSplit()
            composeRule.addToTheSplit("Ana")

            composeRule.mainClock.autoAdvance = false
            composeRule.onNode(saveSplitButton).performClick()
            composeRule.mainClock.advanceTimeBy(gapMillis)
            composeRule.onNode(saveSplitButton).performClick()
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()

            assertEquals(round + 1, lentToAna().size, "$gapMillis ms apart")
        }
    }

    @Test
    fun `a save tapped while the page leaves writes nothing`() {
        composeRule.addToTheSplit("Ana")

        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(hasContentDescription("Volver")).performClick()
        composeRule.mainClock.advanceTimeBy(DOUBLE_TAP_GAP_MILLIS)
        composeRule.onNode(saveSplitButton).performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(emptyList(), lentToAna())
        assertEquals(Money(8_000L), storedLunch())
    }

    @Test
    fun `a spend edited meanwhile is not written over`() {
        composeRule.addToTheSplit("Ana")

        runBlocking {
            host.get<TransactionRepository>().update(
                lunchId,
                TransactionUpdate(TransactionType.Spend, Money(9_000L), "Almuerzo", accountId, null, lunchTime),
            )
        }

        waitFor(hasText("El gasto cambió mientras lo repartías. Revisa las partes"))
        composeRule.onNode(saveSplitButton).assertIsNotEnabled().performClick()
        assertEquals(emptyList(), lentToAna())
        assertEquals(Money(9_000L), storedLunch())
    }

    @Test
    fun `back from the split changes nothing`() {
        composeRule.addToTheSplit("Ana")

        composeRule.onNode(hasContentDescription("Volver")).performClick()

        waitFor(hasContentDescription("Borrar gasto"))
        assertEquals(Money(8_000L), storedLunch())
        assertEquals(emptyList(), lentToAna())
    }

    private fun reopenTheSplit() {
        composeRule.openFromInicio("Almuerzo")
        composeRule.openTheSplit()
    }

    private fun lentToAna(): List<Money> =
        runBlocking { host.get<LoanRepository>().loansWithBalance("ana").first() }.map { it.loan.totalDue }

    private fun storedLunch(): Money? = runBlocking { host.get<TransactionRepository>().find(lunchId)?.amount }

    private fun waitFor(node: SemanticsMatcher) {
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(node).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private suspend fun saveTheLunch() {
        host.get<AccountRepository>().create(AccountUpsert(accountId, "Yape"))
        host.get<TransactionRepository>().create(
            lunchId,
            TransactionInsert(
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

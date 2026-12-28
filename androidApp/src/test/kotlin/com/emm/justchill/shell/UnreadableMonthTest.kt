package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.database.transaction.DefaultTransactionRepository
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionTotals
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.RecoveringRead
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val UNREADABLE: String = "No pudimos leer tu data"
private const val UNREAD_MONTH: String = "No pudimos leer este mes"
private const val LONGER_THAN_THE_RETRIES_MILLIS: Long = 10_000L
private const val LONGER_THAN_A_MESSAGE_MILLIS: Long = 12_000L

@RunWith(RobolectricTestRunner::class)
class UnreadableMonthTest {

    private val lunch = TransactionWithCategory(
        transactionId = TransactionId("lunch"),
        type = TransactionType.Spend,
        amount = Money(1_000L),
        description = "Menú",
        occurredAt = LocalDateTime(2026, Month.AUGUST, 14, 13, 0),
        accountId = AccountId("yape"),
        accountName = "Yape",
        category = null,
    )
    private val rows: RecoveringRead<List<TransactionWithCategory>> = RecoveringRead(listOf(lunch))
    private val totals: RecoveringRead<TransactionTotals> =
        RecoveringRead(TransactionTotals(balance = Money(-1_000L), movementCount = 1L))

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<TransactionRepository> {
                RecoveringMonthRepository(DefaultTransactionRepository(get()), rows, totals)
            }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `coming back to the tab reads the month that could not be read`() {
        failToReadMovimientos()
        composeRule.tab("Cuentas").performClick()

        letTheReadsSucceed()
        composeRule.tab("Movimientos").performClick()

        composeRule.onNodeWithContentDescription("Menú,", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(UNREAD_MONTH, substring = true).assertDoesNotExist()
    }

    @Test
    fun `two reads that fail together show one message`() {
        failToReadMovimientos()

        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_MESSAGE_MILLIS)

        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()
        composeRule.onNodeWithText(UNREAD_MONTH, substring = true).assertIsDisplayed()
    }

    @Test
    fun `a read error held under the pad is not repeated once the month is read`() {
        failToReadMovimientos()
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()

        letTheReadsSucceed()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.onNodeWithContentDescription("Menú,", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()
    }

    private fun failToReadMovimientos() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitUntil(timeoutMillis = LONGER_THAN_THE_RETRIES_MILLIS) {
            composeRule.onAllNodesWithText(UNREADABLE).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(UNREAD_MONTH, substring = true).assertIsDisplayed()
    }

    private fun letTheReadsSucceed() {
        rows.isReadable = true
        totals.isReadable = true
    }
}

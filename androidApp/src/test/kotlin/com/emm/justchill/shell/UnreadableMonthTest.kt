package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.FakeMonthLedgerRepository
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val UNREAD_MONTH: String = "No pudimos leer tus movimientos"
private const val LONGER_THAN_THE_RETRIES_MILLIS: Long = 10_000L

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
    private val ledger = FakeMonthLedgerRepository(lunch)

    @get:Rule(order = 0)
    val host = AppHostRule(overrides = module { factory<MonthLedgerRepository> { ledger } })

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `coming back to the tab reads the month that could not be read`() {
        failToReadTheMonth()
        composeRule.tab("Cuentas").performClick()

        ledger.isReadable.value = true
        composeRule.tab("Inicio").performClick()

        assertTheMonthIsRead()
    }

    @Test
    fun `closing the pad reads the month that could not be read`() {
        failToReadTheMonth()
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()

        ledger.isReadable.value = true
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        assertTheMonthIsRead()
    }

    private fun assertTheMonthIsRead() {
        composeRule.waitUntilDrawn(hasText("Gastaste", substring = true))
        composeRule.onNodeWithText(UNREAD_MONTH).assertDoesNotExist()
    }

    private fun failToReadTheMonth() {
        ledger.isReadable.value = false
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitUntil(timeoutMillis = LONGER_THAN_THE_RETRIES_MILLIS) {
            composeRule.onAllNodesWithText(UNREAD_MONTH).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(UNREAD_MONTH).assertIsDisplayed()
    }
}

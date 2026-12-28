package com.emm.justchill.core.domain.limit

import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LeftToSpendTest {

    private val december: YearMonth = YearMonth(2026, Month.DECEMBER)
    private val firstDay: LocalDate = LocalDate(2026, Month.DECEMBER, 1)
    private val lastDay: LocalDate = LocalDate(2026, Month.DECEMBER, 31)

    @Test
    fun `an uncategorized spend counts against the limit`() {
        assertEquals(Money(70_000L), leftOf(limitCents = 100_000L, spentCents = 30_000L).amount)
    }

    @Test
    fun `an income never counts against the limit`() {
        val withIncome = LeftToSpend(
            limit = Money(100_000L),
            monthByDay = MonthByDay(december, listOf(movement(TransactionType.Income, cents = 30_000L))),
        )

        assertEquals(Money(100_000L), withIncome.amount)
    }

    @Test
    fun `a limit under what is already spent leaves the excess below zero`() {
        assertEquals(Money(-5_000L), leftOf(limitCents = 100_000L, spentCents = 105_000L).amount)
    }

    @Test
    fun `one cent over the limit is over it`() {
        assertTrue(leftOf(limitCents = 100_000L, spentCents = 100_001L).isOverLimit)
    }

    @Test
    fun `spending exactly the limit is not over it`() {
        assertFalse(leftOf(limitCents = 100_000L, spentCents = 100_000L).isOverLimit)
    }

    @Test
    fun `the figure per day counts today among the days left`() {
        assertEquals(Money(1_000L), leftOf(limitCents = 31_000L, spentCents = 0L).perDay(firstDay))
    }

    @Test
    fun `the last day keeps all that is left`() {
        assertEquals(Money(31_000L), leftOf(limitCents = 31_000L, spentCents = 0L).perDay(lastDay))
    }

    @Test
    fun `the figure per day is rounded down to the cent`() {
        assertEquals(Money(3_225L), leftOf(limitCents = 100_000L, spentCents = 0L).perDay(firstDay))
    }

    @Test
    fun `one cent left on the last day still has a figure`() {
        assertEquals(Money(1L), leftOf(limitCents = 100_000L, spentCents = 99_999L).perDay(lastDay))
    }

    @Test
    fun `there is no figure per day once nothing is left`() {
        assertNull(leftOf(limitCents = 100_000L, spentCents = 100_000L).perDay(firstDay))
    }

    @Test
    fun `there is no figure per day once the month is over its limit`() {
        assertNull(leftOf(limitCents = 100_000L, spentCents = 200_000L).perDay(firstDay))
    }

    @Test
    fun `a closed month has no figure per day`() {
        val dayAfterTheMonth = LocalDate(2027, Month.JANUARY, 1)

        assertNull(leftOf(limitCents = 100_000L, spentCents = 0L).perDay(dayAfterTheMonth))
    }

    private fun leftOf(limitCents: Long, spentCents: Long): LeftToSpend = LeftToSpend(
        limit = Money(limitCents),
        monthByDay = MonthByDay(december, listOf(movement(TransactionType.Spend, spentCents))),
    )

    private fun movement(type: TransactionType, cents: Long): Transaction = Transaction(
        transactionId = TransactionId("movement"),
        type = type,
        amount = Money(cents),
        description = "",
        occurredAt = LocalDateTime(2026, Month.DECEMBER, 1, 12, 0),
        accountId = AccountId("cash"),
        categoryId = null,
    )
}

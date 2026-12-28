package com.emm.justchill.core.domain.report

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

class MonthByDayTest {

    private val november: YearMonth = YearMonth(2026, Month.NOVEMBER)
    private val december: YearMonth = YearMonth(2026, Month.DECEMBER)
    private val january: YearMonth = YearMonth(2027, Month.JANUARY)
    private val february: YearMonth = YearMonth(2027, Month.FEBRUARY)
    private val march: YearMonth = YearMonth(2027, Month.MARCH)

    @Test
    fun `an empty month keeps every day at zero`() {
        val empty = MonthByDay(december, emptyList())

        assertEquals(List(31) { Money.Zero }, empty.runningSpend)
    }

    @Test
    fun `an empty month has no net`() {
        assertEquals(Money.Zero, MonthByDay(december, emptyList()).net)
    }

    @Test
    fun `one spend holds the running total from its day to the end of the month`() {
        val oneSpend: MonthByDay = december.with(spend(december, day = 10, cents = 4_000L))

        val expected: List<Money> = List(9) { Money.Zero } + List(22) { Money(4_000L) }
        assertEquals(expected, oneSpend.runningSpend)
    }

    @Test
    fun `a spend on the first day is in the running total of every day`() {
        val firstDay: MonthByDay = december.with(spend(december, day = 1, cents = 700L))

        assertEquals(List(31) { Money(700L) }, firstDay.runningSpend)
    }

    @Test
    fun `a spend in the last minute of the month is in its last day alone`() {
        val lastDay: MonthByDay = december.with(spend(december, day = 31, cents = 700L, hour = 23, minute = 59))

        assertEquals(List(30) { Money.Zero } + Money(700L), lastDay.runningSpend)
    }

    @Test
    fun `a day adds up its spends whatever their order`() {
        val sameDay: MonthByDay = december.with(
            spend(december, day = 31, cents = 50L),
            spend(december, day = 2, cents = 1_250L),
            spend(december, day = 2, cents = 1_800L),
        )

        assertEquals(listOf(Money.Zero, Money(3_050L)) + List(28) { Money.Zero } + Money(50L), sameDay.spendByDay)
    }

    @Test
    fun `the month's spend is the sum of its spends`() {
        val month: MonthByDay = december.with(
            spend(december, day = 2, cents = 1_250L),
            income(december, day = 3, cents = 9_000L),
            spend(december, day = 20, cents = 1_800L),
        )

        assertEquals(Money(3_050L), month.spend)
    }

    @Test
    fun `the month's income is the sum of its incomes`() {
        val month: MonthByDay = december.with(
            income(december, day = 1, cents = 320_000L),
            spend(december, day = 2, cents = 1_250L),
            income(december, day = 3, cents = 9_000L),
        )

        assertEquals(Money(329_000L), month.income)
    }

    @Test
    fun `a month that spent more than it earned has a negative net`() {
        val month: MonthByDay = december.with(
            income(december, day = 1, cents = 1_000L),
            spend(december, day = 2, cents = 1_250L),
        )

        assertEquals(Money(-250L), month.net)
    }

    @Test
    fun `a month of only income keeps its running spend at zero`() {
        val onlyIncome: MonthByDay = december.with(income(december, day = 5, cents = 320_000L))

        assertEquals(List(31) { Money.Zero }, onlyIncome.runningSpend)
    }

    @Test
    fun `February runs for 28 days`() {
        val month: MonthByDay = february.with(spend(february, day = 28, cents = 700L))

        assertEquals(List(27) { Money.Zero } + Money(700L), month.runningSpend)
    }

    @Test
    fun `February of a leap year runs for 29 days`() {
        val leapFebruary = YearMonth(2028, Month.FEBRUARY)

        val month: MonthByDay = leapFebruary.with(spend(leapFebruary, day = 29, cents = 700L))

        assertEquals(List(28) { Money.Zero } + Money(700L), month.runningSpend)
    }

    @Test
    fun `a transaction of another month counts in no total`() {
        val month: MonthByDay = december.with(
            spend(november, day = 30, cents = 5_000L),
            income(january, day = 1, cents = 5_000L),
            spend(december.copy(year = 2025), day = 10, cents = 5_000L),
            spend(december, day = 10, cents = 100L),
        )

        assertEquals(Money(100L) to Money.Zero, month.spend to month.income)
    }

    @Test
    fun `the line of the current month ends today`() {
        val month: MonthByDay = december.with(spend(december, day = 2, cents = 900L))

        val line: List<Money> = month.runningSpendUntil(LocalDate(2026, Month.DECEMBER, 3))

        assertEquals(listOf(Money.Zero, Money(900L), Money(900L)), line)
    }

    @Test
    fun `the line of a finished month reaches its last day`() {
        val month: MonthByDay = november.with(spend(november, day = 30, cents = 900L))

        val line: List<Money> = month.runningSpendUntil(LocalDate(2026, Month.DECEMBER, 3))

        assertEquals(List(29) { Money.Zero } + Money(900L), line)
    }

    @Test
    fun `a month still to come has no line`() {
        val month: MonthByDay = january.with()

        assertEquals(emptyList(), month.runningSpendUntil(LocalDate(2026, Month.DECEMBER, 31)))
    }

    @Test
    fun `the month before counts only up to the same day`() {
        val monthBefore: MonthByDay = november.with(
            spend(november, day = 27, cents = 130_000L),
            spend(november, day = 28, cents = 29_000L),
        )
        val month: MonthByDay = december.with(spend(december, day = 27, cents = 115_750L))

        val difference: Money = month.spendDifferenceUntil(LocalDate(2026, Month.DECEMBER, 27), monthBefore)

        assertEquals(Money(-14_250L), difference)
    }

    @Test
    fun `a spend dated after today stays out of the difference`() {
        val monthBefore: MonthByDay = november.with(spend(november, day = 1, cents = 1_000L))
        val month: MonthByDay = december.with(
            spend(december, day = 27, cents = 1_200L),
            spend(december, day = 28, cents = 9_000L),
        )

        val difference: Money = month.spendDifferenceUntil(LocalDate(2026, Month.DECEMBER, 27), monthBefore)

        assertEquals(Money(200L), difference)
    }

    @Test
    fun `a shorter month before counts whole from its last day on`() {
        val monthBefore: MonthByDay = february.with(spend(february, day = 28, cents = 10_000L))
        val month: MonthByDay = march.with(spend(march, day = 1, cents = 10_500L))

        val difference: Money = month.spendDifferenceUntil(LocalDate(2027, Month.MARCH, 31), monthBefore)

        assertEquals(Money(500L), difference)
    }

    @Test
    fun `a finished month leaves out the days its longer month before has beyond it`() {
        val monthBefore: MonthByDay = january.with(
            spend(january, day = 28, cents = 1_000L),
            spend(january, day = 29, cents = 9_000L),
        )
        val month: MonthByDay = february.with(spend(february, day = 1, cents = 1_200L))

        val difference: Money = month.spendDifferenceUntil(LocalDate(2027, Month.MARCH, 15), monthBefore)

        assertEquals(Money(200L), difference)
    }

    @Test
    fun `January compares with December of the year before`() {
        val monthBefore: MonthByDay = january.previous().with(spend(december, day = 1, cents = 5_000L))
        val month: MonthByDay = january.with(spend(january, day = 1, cents = 7_000L))

        val difference: Money = month.spendDifferenceUntil(LocalDate(2027, Month.JANUARY, 1), monthBefore)

        assertEquals(Money(2_000L), difference)
    }

    private fun YearMonth.with(vararg transactions: Transaction): MonthByDay = MonthByDay(this, transactions.toList())

    private fun spend(month: YearMonth, day: Int, cents: Long, hour: Int = 12, minute: Int = 0): Transaction =
        transaction(TransactionType.Spend, LocalDateTime(month.year, month.month, day, hour, minute), cents)

    private fun income(month: YearMonth, day: Int, cents: Long): Transaction =
        transaction(TransactionType.Income, LocalDateTime(month.year, month.month, day, 12, 0), cents)

    private fun transaction(type: TransactionType, occurredAt: LocalDateTime, cents: Long): Transaction = Transaction(
        transactionId = TransactionId("tx-$type-$occurredAt-$cents"),
        type = type,
        amount = Money(cents),
        description = "",
        occurredAt = occurredAt,
        accountId = AccountId("acc-1"),
        categoryId = null,
    )
}

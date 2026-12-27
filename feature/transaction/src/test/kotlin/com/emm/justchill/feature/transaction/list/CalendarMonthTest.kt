package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val AUGUST: YearMonth = YearMonth(2026, Month.AUGUST)
private val JULY: YearMonth = YearMonth(2026, Month.JULY)
private val TODAY: LocalDate = LocalDate(2026, Month.AUGUST, 10)

class CalendarMonthTest {

    @Test
    fun `a month that starts on Monday leaves no blank before it`() {
        assertEquals(LocalDate(2026, Month.JUNE, 1), YearMonth(2026, Month.JUNE).weeksFromMonday().first().first())
    }

    @Test
    fun `a month that starts on Sunday leaves six blanks before it`() {
        val firstWeek: List<LocalDate?> = YearMonth(2026, Month.NOVEMBER).weeksFromMonday().first()

        assertEquals(List(6) { null } + LocalDate(2026, Month.NOVEMBER, 1), firstWeek)
    }

    @Test
    fun `a month holds every one of its days once`() {
        val lengths: Map<YearMonth, Int> = mapOf(
            YearMonth(2026, Month.FEBRUARY) to 28,
            YearMonth(2028, Month.FEBRUARY) to 29,
            YearMonth(2026, Month.NOVEMBER) to 30,
            YearMonth(2026, Month.DECEMBER) to 31,
        )

        lengths.forEach { (month: YearMonth, length: Int) ->
            val numbers: List<Int> = month.weeksFromMonday().flatten().mapNotNull { date: LocalDate? -> date?.day }
            assertEquals((1..length).toList(), numbers, "$month")
        }
    }

    @Test
    fun `a month takes from four to six weeks`() {
        val weeks: Map<YearMonth, Int> = mapOf(
            YearMonth(2027, Month.FEBRUARY) to 4,
            YearMonth(2026, Month.DECEMBER) to 5,
            YearMonth(2026, Month.AUGUST) to 6,
        )

        weeks.forEach { (month: YearMonth, count: Int) -> assertEquals(count, month.weeksFromMonday().size, "$month") }
    }

    @Test
    fun `every week has seven places`() {
        assertEquals(List(6) { 7 }, AUGUST.weeksFromMonday().map { week: List<LocalDate?> -> week.size })
    }

    @Test
    fun `a day that holds only income has no spend`() {
        val day: CalendarDay = dayOf(row("salary", TransactionType.Income, 320_000L))

        assertNull(day.spend)
        assertEquals(Money(320_000L), day.income)
    }

    @Test
    fun `a day adds up its spend apart from its income`() {
        val day: CalendarDay = dayOf(
            row("lunch", TransactionType.Spend, 1_000L),
            row("taxi", TransactionType.Spend, 500L),
            row("refund", TransactionType.Income, 300L),
            row("gift", TransactionType.Income, 200L),
        )

        assertEquals(Money(1_500L) to Money(500L), day.spend to day.income)
    }

    @Test
    fun `the newest month comes first`() {
        val months: List<CalendarMonth> = listOf(
            row("july", TransactionType.Spend, 100L, month = JULY),
            row("august", TransactionType.Spend, 100L),
        ).toCalendarMonths(TODAY)

        assertEquals(listOf(AUGUST, JULY), months.map(CalendarMonth::month))
    }

    @Test
    fun `tomorrow is still to come`() {
        assertTrue(august().isStillToCome(LocalDate(2026, Month.AUGUST, 11)))
    }

    @Test
    fun `today is not still to come`() {
        assertFalse(august().isStillToCome(TODAY))
    }

    @Test
    fun `a day is spoken with its date, its exact totals and its count`() {
        val day: CalendarDay = dayOf(
            row("lunch", TransactionType.Spend, 123_456L),
            row("refund", TransactionType.Income, 300L),
        )

        assertEquals(
            "Miércoles 5, gastaste ${CURRENCY_PREFIX}1,234.56, entró ${CURRENCY_PREFIX}3.00, 2 movimientos",
            day.spokenSummary(isMonthNamed = false),
        )
    }

    @Test
    fun `a day of the results is spoken with its month`() {
        val day: CalendarDay = dayOf(row("lunch", TransactionType.Spend, 1_000L))

        assertEquals(
            "Miércoles 5 de agosto de 2026, gastaste ${CURRENCY_PREFIX}10.00, 1 movimiento",
            day.spokenSummary(isMonthNamed = true),
        )
    }

    private fun august(): CalendarMonth =
        listOf(row("lunch", TransactionType.Spend, 1_000L)).toCalendarMonths(TODAY).single()

    private fun dayOf(vararg rows: TransactionWithCategory): CalendarDay =
        rows.toList().toCalendarMonths(TODAY).single().days.values.single()

    private fun row(
        id: String,
        type: TransactionType,
        cents: Long,
        month: YearMonth = AUGUST,
    ): TransactionWithCategory = transactionFixture(id, type, cents, month)
}

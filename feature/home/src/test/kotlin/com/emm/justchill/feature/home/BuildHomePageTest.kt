package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class BuildHomePageTest {

    private val today: LocalDate = december(27)

    @Test
    fun `a ledger with no movement is empty`() {
        assertEquals(
            HomePage.EmptyLedger(today),
            buildHomePage(today, YearMonth.of(today), ledgerOn(today, emptyList()), limitThatIsNotOffered(null)),
        )
    }

    @Test
    fun `a month with nothing in a ledger that has movements has no days`() {
        assertEquals(emptyList(), daysOf(spend(november(30), 500L)))
    }

    @Test
    fun `the last day comes first`() {
        val days: List<MonthDayUi> =
            daysOf(spend(december(2), 100L), spend(december(27), 100L), spend(december(15), 100L))

        assertEquals(listOf(december(27), december(15), december(2)), days.map(MonthDayUi::date))
    }

    @Test
    fun `the first day of the month is in it`() {
        assertEquals(listOf(december(1)), daysOf(spend(december(1), 100L)).map(MonthDayUi::date))
    }

    @Test
    fun `the last minute of the month before is not in it`() {
        val lastMinute: TransactionWithCategory =
            spend(november(30), 100L).copy(occurredAt = LocalDateTime(november(30), LocalTime(23, 59, 59)))

        assertEquals(emptyList(), daysOf(lastMinute))
    }

    @Test
    fun `the last minute of the month is in it`() {
        val lastMinute: TransactionWithCategory =
            spend(december(31), 100L).copy(occurredAt = LocalDateTime(december(31), LocalTime(23, 59, 59)))

        assertEquals(listOf(december(31)), daysOf(lastMinute).map(MonthDayUi::date))
    }

    @Test
    fun `the first minute of the next month is not in it`() {
        assertEquals(emptyList(), daysOf(spend(LocalDate(2027, Month.JANUARY, 1), 100L)))
    }

    @Test
    fun `the same month of another year is not in it`() {
        assertEquals(emptyList(), daysOf(spend(LocalDate(2025, Month.DECEMBER, 27), 100L)))
    }

    @Test
    fun `a movement dated after today has its day over today's`() {
        val days: List<MonthDayUi> = daysOf(spend(december(27), 100L), spend(december(28), 200L))

        assertEquals(listOf("Lunes 28", "Hoy"), days.map(MonthDayUi::title))
    }

    @Test
    fun `yesterday is named with its weekday`() {
        assertEquals("Ayer, sábado 26", daysOf(spend(december(26), 100L)).single().title)
    }

    @Test
    fun `an older day is named by its weekday`() {
        assertEquals("Viernes 25", daysOf(spend(december(25), 100L)).single().title)
    }

    @Test
    fun `the latest movement of a day comes first`() {
        val breakfast: TransactionWithCategory = at(LocalTime(8, 0), id = "breakfast")
        val dinner: TransactionWithCategory = at(LocalTime(20, 0), id = "dinner")

        assertEquals(listOf("dinner", "breakfast"), idsOfToday(breakfast, dinner))
    }

    @Test
    fun `movements of the same minute keep one order however they are read`() {
        val first: TransactionWithCategory = at(LocalTime(8, 0), id = "a")
        val second: TransactionWithCategory = at(LocalTime(8, 0), id = "b")

        assertEquals(idsOfToday(first, second), idsOfToday(second, first))
    }

    @Test
    fun `a day adds up what was spent without what came in`() {
        val days: List<MonthDayUi> =
            daysOf(spend(today, 1_800L), spend(today, 1_250L), income(today, 320_000L))

        assertEquals(Money(3_050L), days.single().spend)
    }

    @Test
    fun `a day when money only came in has no total`() {
        assertEquals(null, daysOf(income(today, 320_000L)).single().spend)
    }

    @Test
    fun `the days add up to the figure of the month`() {
        val page: HomePage.Answered = pageOn(
            today,
            spend(december(2), 100L),
            spend(december(27), 1_250L),
            spend(december(28), 900L),
            income(december(15), 5_000L),
            spend(november(30), 7_000L),
        )

        assertEquals(Money(2_250L), page.days.mapNotNull(MonthDayUi::spend).reduce(Money::plus))
        assertEquals(Money(2_250L), page.answer.spend)
    }

    @Test
    fun `a closed month has its own days`() {
        assertEquals(
            listOf("Lunes 30", "Viernes 20", "Domingo 15", "Lunes 2"),
            closedNovember().days.map(MonthDayUi::title),
        )
    }

    @Test
    fun `the first month is the one of the first movement`() {
        val page: HomePage.Answered = pageOfNewLedger(today, spend(LocalDate(2025, Month.JANUARY, 31), 100L))

        assertEquals(YearMonth(2025, Month.JANUARY), page.firstMonth)
    }

    private fun daysOf(vararg transactions: TransactionWithCategory): List<MonthDayUi> {
        val page: HomePage = buildHomePage(
            today,
            YearMonth.of(today),
            ledgerOn(today, transactions.toList()),
            limitThatIsNotOffered(null),
        )
        return assertIs<HomePage.Answered>(page).days
    }

    private fun idsOfToday(vararg transactions: TransactionWithCategory): List<String> =
        daysOf(*transactions).single().transactions.map { transaction -> transaction.transactionId.value }

    private fun at(time: LocalTime, id: String): TransactionWithCategory =
        spend(today, 100L).copy(transactionId = TransactionId(id), occurredAt = LocalDateTime(today, time))
}

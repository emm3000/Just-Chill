package com.emm.justchill.core.ui.sheets

import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals

class MonthWeeksTest {

    @Test
    fun `a February that begins on Monday has four weeks`() {
        val weeks: List<List<LocalDate?>> = YearMonth(2027, Month.FEBRUARY).weeks()

        assertEquals(4, weeks.size)
        assertEquals(LocalDate(2027, Month.FEBRUARY, 28), weeks.last().last())
    }

    @Test
    fun `a leap February keeps its last day`() {
        assertEquals(
            LocalDate(2028, Month.FEBRUARY, 29),
            YearMonth(2028, Month.FEBRUARY).weeks().flatten().filterNotNull().last(),
        )
    }

    @Test
    fun `a month that begins on Tuesday leaves Monday empty`() {
        val firstWeek: List<LocalDate?> = YearMonth(2026, Month.DECEMBER).weeks().first()

        assertEquals(listOf(null, LocalDate(2026, Month.DECEMBER, 1)), firstWeek.take(2))
    }

    @Test
    fun `a month of 31 days that begins on Saturday has the most weeks`() {
        assertEquals(WEEKS_OF_THE_LONGEST_MONTH, YearMonth(2026, Month.AUGUST).weeks().size)
    }

    @Test
    fun `every week has seven places`() {
        assertEquals(setOf(7), YearMonth(2026, Month.AUGUST).weeks().map(List<LocalDate?>::size).toSet())
    }
}

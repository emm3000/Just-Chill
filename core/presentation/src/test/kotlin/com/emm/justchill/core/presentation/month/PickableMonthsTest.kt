package com.emm.justchill.core.presentation.month

import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals

class PickableMonthsTest {

    private val november = YearMonth(2026, Month.NOVEMBER)
    private val december = YearMonth(2026, Month.DECEMBER)
    private val january = YearMonth(2027, Month.JANUARY)

    @Test
    fun `the months go from the first of the ledger to the current one`() {
        assertEquals(
            listOf(november, december, january),
            pickableMonths(firstMonth = november, shownMonth = january, currentMonth = january),
        )
    }

    @Test
    fun `the month shown is offered when the ledger begins after it`() {
        assertEquals(
            listOf(november, december),
            pickableMonths(firstMonth = december, shownMonth = november, currentMonth = december),
        )
    }

    @Test
    fun `the month shown is offered when the phone goes back to an earlier one`() {
        assertEquals(
            listOf(november, december),
            pickableMonths(firstMonth = december, shownMonth = december, currentMonth = november),
        )
    }
}

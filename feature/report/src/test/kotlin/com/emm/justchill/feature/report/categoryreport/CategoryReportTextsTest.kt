package com.emm.justchill.feature.report.categoryreport

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.feature.report.MonthSpendUi
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CategoryReportTextsTest {

    private val today = LocalDate(2026, Month.DECEMBER, 27)
    private val lunch: CategoryMovementUi = decemberFood.movements.first()

    @Test
    fun `the figure says its month`() {
        assertEquals("En diciembre", decemberFood.spendLabel)
    }

    @Test
    fun `a month of another year says which`() {
        val seenInJanuary: CategoryReportUi = decemberFood.copy(today = LocalDate(2027, Month.JANUARY, 2))

        assertEquals("En diciembre 2026", seenInJanuary.spendLabel)
    }

    @Test
    fun `the figure is explained by its share beside its difference`() {
        assertEquals(
            "32\u00A0% de lo que gastaste. S/\u00A037.60 más que hace un mes.",
            decemberFood.explanation,
        )
    }

    @Test
    fun `a closed month is compared with the month before by name`() {
        assertEquals(
            "32\u00A0% de lo que gastaste. S/\u00A039.00 más que en octubre.",
            novemberFood.explanation,
        )
    }

    @Test
    fun `a share under one percent is never told as zero`() {
        assertEquals(
            "<\u00A01\u00A0% de lo que gastaste.",
            decemberFood.copy(wholePercentOfMonth = 0, differenceWithMonthBefore = null).explanation,
        )
    }

    @Test
    fun `nothing spent has no share`() {
        assertEquals("S/\u00A0338.00 menos que hace un mes.", foodWithNothingInDecember.explanation)
    }

    @Test
    fun `nothing spent with nothing to compare is not explained`() {
        assertNull(foodWithNothingInDecember.copy(differenceWithMonthBefore = null).explanation)
    }

    @Test
    fun `months with nothing spent in the category are not compared`() {
        val idle: CategoryReportUi = decemberFood.copy(
            lastMonths = decemberFood.lastMonths.map { month: MonthSpendUi -> month.copy(spend = Money.Zero) },
        )

        assertEquals(6, decemberFood.comparedMonths.size)
        assertEquals(emptyList(), idle.comparedMonths)
    }

    @Test
    fun `the current month still has time for a first spend`() {
        assertEquals("Aún no hay gastos aquí en diciembre.", foodWithNothingInDecember.noMovementsText)
    }

    @Test
    fun `a closed month has no time left`() {
        assertEquals("No hay gastos aquí en noviembre.", novemberFood.noMovementsText)
    }

    @Test
    fun `a movement is titled by its note`() {
        assertEquals("Almuerzo", lunch.title(categoryName = "Comida"))
    }

    @Test
    fun `a movement with no note is titled by its category`() {
        assertEquals("Comida", lunch.copy(note = " ").title(categoryName = "Comida"))
    }

    @Test
    fun `a movement of today says so`() {
        assertEquals("Hoy · Yape", lunch.dayAndAccount(today))
    }

    @Test
    fun `a movement of the day before says so`() {
        assertEquals("Ayer · Yape", lunch.copy(date = LocalDate(2026, Month.DECEMBER, 26)).dayAndAccount(today))
    }

    @Test
    fun `an older movement says its weekday beside its day`() {
        assertEquals("Viernes 25 · Yape", lunch.copy(date = LocalDate(2026, Month.DECEMBER, 25)).dayAndAccount(today))
    }
}

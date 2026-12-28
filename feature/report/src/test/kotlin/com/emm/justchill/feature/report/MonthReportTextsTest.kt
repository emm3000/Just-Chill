package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MonthReportTextsTest {

    @Test
    fun `a month of this year goes without its year`() {
        assertEquals("Noviembre", reportTitle(november, currentMonth = december))
    }

    @Test
    fun `a month of another year says which`() {
        assertEquals("Diciembre 2025", reportTitle(YearMonth(2025, Month.DECEMBER), currentMonth = december))
    }

    @Test
    fun `the current month compares with a month ago`() {
        assertEquals("S/\u00A0142.50 menos que hace un mes", decemberReport.differenceText)
    }

    @Test
    fun `a closed month compares with the month before by name`() {
        assertEquals("S/\u00A0110.00 más que en octubre", novemberReport.differenceText)
    }

    @Test
    fun `the same spend is said as the same`() {
        assertEquals(
            "Lo mismo que en octubre",
            novemberReport.copy(differenceWithMonthBefore = Money.Zero).differenceText,
        )
    }

    @Test
    fun `nothing to compare with says nothing`() {
        assertNull(decemberReport.copy(differenceWithMonthBefore = null).differenceText)
    }

    @Test
    fun `a closed month names itself beside what was spent`() {
        assertEquals("Gastaste en noviembre", novemberReport.spendLabel)
    }

    @Test
    fun `a closed month says what was spent of each hundred that came in`() {
        assertEquals(
            "De cada S/\u00A0100 que entraron, gastaste S/\u00A050 y te quedaron S/\u00A050.",
            novemberReport.closingText,
        )
    }

    @Test
    fun `the current month is not closed with a sentence`() {
        assertNull(decemberReport.closingText)
    }

    @Test
    fun `a closed month with nothing in says nothing of each hundred`() {
        assertNull(novemberReport.copy(income = Money.Zero).closingText)
    }

    @Test
    fun `one cent left of a fortune is told as one sol left`() {
        assertEquals(
            "De cada S/\u00A0100 que entraron, gastaste S/\u00A099 y te quedaron S/\u00A01.",
            novemberReport.copy(spend = Money(319_999L)).closingText,
        )
    }

    @Test
    fun `one cent spent of a fortune is told as one sol spent`() {
        assertEquals(
            "De cada S/\u00A0100 que entraron, gastaste S/\u00A01 y te quedaron S/\u00A099.",
            novemberReport.copy(spend = Money(1L)).closingText,
        )
    }

    @Test
    fun `a closed month with no spend kept all of each hundred`() {
        assertEquals(
            "De cada S/\u00A0100 que entraron, gastaste S/\u00A00 y te quedaron S/\u00A0100.",
            novemberReport.copy(spend = Money.Zero).closingText,
        )
    }

    @Test
    fun `spending exactly what came in is said in words`() {
        assertEquals("Gastaste todo lo que entró.", novemberReport.copy(spend = Money(320_000L)).closingText)
    }

    @Test
    fun `one cent over what came in is told to the cent`() {
        assertEquals(
            "Gastaste S/\u00A00.01 más de lo que entró.",
            novemberReport.copy(spend = Money(320_001L)).closingText,
        )
    }

    @Test
    fun `the months up to now are the reader's last ones`() {
        assertEquals("Tus últimos seis meses", decemberReport.lastMonthsTitle)
    }

    @Test
    fun `the months up to a closed one name it`() {
        assertEquals("Los cinco meses hasta noviembre", novemberReport.lastMonthsTitle)
    }

    @Test
    fun `two months are compared`() {
        assertEquals(2, decemberReport.copy(lastMonths = decemberReport.lastMonths.takeLast(2)).comparedMonths.size)
    }

    @Test
    fun `a single month has nothing to compare with`() {
        val firstMonth: MonthReportUi = decemberReport.copy(lastMonths = decemberReport.lastMonths.takeLast(1))

        assertEquals(emptyList(), firstMonth.comparedMonths)
    }

    @Test
    fun `months with no spend are not compared`() {
        val onlyIncome: MonthReportUi = decemberReport.copy(
            lastMonths = decemberReport.lastMonths.map { month: MonthSpendUi -> month.copy(spend = Money.Zero) },
        )

        assertEquals(emptyList(), onlyIncome.comparedMonths)
    }

    @Test
    fun `a share under one percent is never told as zero`() {
        assertEquals(
            listOf("65\u00A0%", "35\u00A0%", "<\u00A01\u00A0%"),
            decemberReport.categories.map(CategorySpendUi::percentText),
        )
    }
}

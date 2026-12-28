package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals

class MonthSheetCopyTest {

    private val lastDecember: YearMonth = YearMonth(2025, Month.DECEMBER)

    @Test
    fun `a month of this year goes without its year`() {
        assertEquals("Noviembre" to "Nov", NOVEMBER.pageTitle(DECEMBER) to NOVEMBER.chipLabel(DECEMBER))
    }

    @Test
    fun `a month of another year says which`() {
        assertEquals(
            "Diciembre 2025" to "Dic 2025",
            lastDecember.pageTitle(DECEMBER) to lastDecember.chipLabel(DECEMBER),
        )
    }

    @Test
    fun `a day says what was spent in it to the cent`() {
        assertEquals("jueves 24 de diciembre, gastaste S/\u00A01,234.56", spokenDay(24, spend(december(24), 123_456L)))
    }

    @Test
    fun `today is called so`() {
        assertEquals("Hoy, domingo 27 de diciembre, gastaste S/\u00A01.00", spokenDay(27, spend(december(27), 100L)))
    }

    @Test
    fun `a day when money only came in says that nothing was spent`() {
        assertEquals("martes 15 de diciembre, no gastaste nada", spokenDay(15, income(december(15), 100L)))
    }

    @Test
    fun `a day with nothing says so`() {
        assertEquals("sábado 26 de diciembre, nada anotado", spokenDay(26))
    }

    @Test
    fun `a day still to come is only named`() {
        assertEquals("lunes 28 de diciembre", spokenDay(28))
    }

    private fun spokenDay(day: Int, vararg transactions: TransactionWithCategory): String {
        val date: LocalDate = december(day)
        return date.spokenDay(pageOn(december(27), *transactions).days.singleOrNull(), today = december(27))
    }
}

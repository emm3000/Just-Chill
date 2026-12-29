package com.emm.justchill.core.presentation.format

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals

class SpanishFormatGoldenTest {

    private val jun13 = LocalDate(2026, Month.JUNE, 13)

    @Test fun longDate_matches_FormatStyle_LONG() {
        assertEquals("13 de junio de 2026", SpanishDateFormat.longDate(jun13))
    }

    @Test fun dayShortMonth_matches_d_MMM() {
        assertEquals("13 jun", SpanishDateFormat.dayShortMonth(jun13))
    }

    @Test fun monthYear_matches_MMMM_yyyy() {
        assertEquals("septiembre 2026", SpanishDateFormat.monthYear(2026, Month.SEPTEMBER))
    }

    @Test fun shortMonth_september_is_sept() {
        assertEquals("sept", SpanishDateFormat.shortMonth(Month.SEPTEMBER))
        assertEquals("ene", SpanishDateFormat.shortMonth(Month.JANUARY))
        assertEquals("dic", SpanishDateFormat.shortMonth(Month.DECEMBER))
    }

    @Test fun fullWeekday_matches_DayOfWeek_FULL() {
        assertEquals("lunes", SpanishDateFormat.fullWeekday(1))
        assertEquals("miércoles", SpanishDateFormat.fullWeekday(3))
        assertEquals("sábado", SpanishDateFormat.fullWeekday(6))
        assertEquals("domingo", SpanishDateFormat.fullWeekday(7))
    }

    @Test fun titlecaseFirstChar_only_touches_first_char() {
        assertEquals("13 jun", "13 jun".titlecaseFirstChar())
        assertEquals("Septiembre 2026", "septiembre 2026".titlecaseFirstChar())
        assertEquals("", "".titlecaseFirstChar())
    }

    @Test fun cents_matches_DecimalFormat_and_esPE_NumberFormat() {
        assertEquals("0.00", NumberFormatEs.cents(0))
        assertEquals("0.01", NumberFormatEs.cents(1))
        assertEquals("1.00", NumberFormatEs.cents(100))
        assertEquals("1,234.56", NumberFormatEs.cents(123456))
        assertEquals("1,234,567.50", NumberFormatEs.cents(123456750))
        assertEquals("1,000,000.00", NumberFormatEs.cents(100000000))
        assertEquals("99,999,999,999.99", NumberFormatEs.cents(9999999999999))
    }

    @Test fun `cents drops the sign for the caller to write`() {
        assertEquals("12.34", NumberFormatEs.cents(-1234))
    }

    @Test fun integer_matches_esPE_IntegerInstance() {
        assertEquals("0", NumberFormatEs.integer(0))
        assertEquals("999", NumberFormatEs.integer(999))
        assertEquals("1,000", NumberFormatEs.integer(1000))
        assertEquals("1,234,567", NumberFormatEs.integer(1234567))
    }

    @Test fun integerRounded_matches_esPE_zeroFraction_NumberFormat() {
        assertEquals("1,235", NumberFormatEs.integerRounded(1234.56))
        assertEquals("0", NumberFormatEs.integerRounded(0.0))
        assertEquals("1", NumberFormatEs.integerRounded(0.6))
        assertEquals("1,000", NumberFormatEs.integerRounded(999.5))
        assertEquals("1,234", NumberFormatEs.integerRounded(1234.5))
        assertEquals("1,236", NumberFormatEs.integerRounded(1235.5))
        assertEquals("1,234,568", NumberFormatEs.integerRounded(1234567.6))
    }
}

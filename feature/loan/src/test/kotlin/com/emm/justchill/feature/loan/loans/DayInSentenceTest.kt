package com.emm.justchill.feature.loan.loans

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals

class DayInSentenceTest {

    @Test
    fun `the reader's day is hoy`() {
        assertEquals("hoy", dayInSentence(LocalDate(2026, Month.DECEMBER, 28), today))
    }

    @Test
    fun `the day before is ayer`() {
        assertEquals("ayer", dayInSentence(LocalDate(2026, Month.DECEMBER, 27), today))
    }

    @Test
    fun `two days before is a date`() {
        assertEquals("el 26 de diciembre", dayInSentence(LocalDate(2026, Month.DECEMBER, 26), today))
    }

    @Test
    fun `the first day of the year has no year`() {
        assertEquals("el 1 de enero", dayInSentence(LocalDate(2026, Month.JANUARY, 1), today))
    }

    @Test
    fun `the last day of another year says which`() {
        assertEquals("el 31 de diciembre de 2025", dayInSentence(LocalDate(2025, Month.DECEMBER, 31), today))
    }

    @Test
    fun `the last day of the year is ayer on the first of the next`() {
        val newYear: LocalDate = LocalDate(2027, Month.JANUARY, 1)

        assertEquals("ayer", dayInSentence(LocalDate(2026, Month.DECEMBER, 31), newYear))
    }

    @Test
    fun `a day after today is a date like any other`() {
        assertEquals("el 29 de diciembre", dayInSentence(LocalDate(2026, Month.DECEMBER, 29), today))
    }
}

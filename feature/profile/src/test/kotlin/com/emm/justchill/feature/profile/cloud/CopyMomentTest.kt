package com.emm.justchill.feature.profile.cloud

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Test
import kotlin.test.assertEquals

class CopyMomentTest {

    @Test
    fun `a copy of today says its hour`() {
        assertEquals("de hoy a las 9:12", momentOn(day = 27).ofWhen())
    }

    @Test
    fun `a copy of yesterday says its hour`() {
        assertEquals("de ayer a las 9:12", momentOn(day = 26).ofWhen())
    }

    @Test
    fun `an older copy says its day`() {
        assertEquals("del 25 de diciembre", momentOn(day = 25).ofWhen())
    }

    @Test
    fun `a copy of another year names it`() {
        val moment = CopyMoment(LocalDateTime(2025, Month.DECEMBER, 31, 9, 12), LocalDate(2026, Month.JANUARY, 2))

        assertEquals("del 31 de diciembre de 2025", moment.ofWhen())
    }

    @Test
    fun `one o'clock takes its own article`() {
        assertEquals("de hoy a la 1:05", CopyMoment(decemberAt(day = 27, hour = 1, minute = 5), dec27).ofWhen())
        assertEquals("de hoy a las 13:05", CopyMoment(decemberAt(day = 27, hour = 13, minute = 5), dec27).ofWhen())
        assertEquals("de hoy a las 0:05", CopyMoment(decemberAt(day = 27, hour = 0, minute = 5), dec27).ofWhen())
    }

    @Test
    fun `a clock set back never gives negative days`() {
        assertEquals(0, CopyMoment(decemberAt(day = 28), dec27).daysAgo)
    }
}

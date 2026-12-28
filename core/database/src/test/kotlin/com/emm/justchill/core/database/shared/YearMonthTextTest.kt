package com.emm.justchill.core.database.shared

import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class YearMonthTextTest {

    @Test
    fun `a month is written as its year, a dash, its two digits`() {
        assertEquals("2026-01", YearMonth(2026, Month.JANUARY).toYearMonthText())
        assertEquals("2026-12", YearMonth(2026, Month.DECEMBER).toYearMonthText())
    }

    @Test
    fun `a written month reads back`() {
        assertEquals(YearMonth(2026, Month.JANUARY), "2026-01".toYearMonthOrNull())
        assertEquals(YearMonth(2026, Month.DECEMBER), "2026-12".toYearMonthOrNull())
    }

    @Test
    fun `text that is no month reads as null`() {
        val unreadable: List<String> = listOf("", "2026", "2026-00", "2026-13", "2026-7", "2026-07-01", "abcd-ef")

        unreadable.forEach { text: String -> assertNull(text.toYearMonthOrNull(), text) }
    }
}

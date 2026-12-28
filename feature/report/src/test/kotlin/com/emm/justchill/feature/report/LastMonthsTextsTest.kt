package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LastMonthsTextsTest {

    private val formerLimit = Money(150_000L)
    private val newLimit = Money(180_000L)

    @Test
    fun `months with no limit say nothing of one`() {
        assertNull(monthsUntilDecember(listOf(null, null)).limitText)
    }

    @Test
    fun `one limit for every month is told by its amount`() {
        assertEquals("Límite S/\u00A01,800", monthsUntilDecember(listOf(newLimit, newLimit)).limitText)
    }

    @Test
    fun `a first limit is told by its amount`() {
        assertEquals("Límite S/\u00A01,800", monthsUntilDecember(listOf(null, newLimit)).limitText)
    }

    @Test
    fun `a limit that changed names the month it belongs to`() {
        assertEquals("Límite de diciembre S/\u00A01,800", monthsUntilDecember(listOf(formerLimit, newLimit)).limitText)
    }

    @Test
    fun `a limit taken away is never told as the one of the month shown`() {
        assertEquals("Límite en puntos", monthsUntilDecember(listOf(formerLimit, null)).limitText)
    }

    private fun monthsUntilDecember(limits: List<Money?>): List<MonthSpendUi> =
        YearMonth.windowEndingAt(december, limits.size)
            .zip(limits) { month: YearMonth, limit: Money? -> MonthSpendUi(month, Money(100_000L), limit) }
}

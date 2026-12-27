package com.emm.justchill.feature.report

import kotlin.test.Test
import kotlin.test.assertEquals

class ReportAmountFormatTest {

    @Test
    fun `a deficit rate takes the minus sign and never the hyphen`() {
        assertEquals("−12%", formatRatePercent(-12))
    }

    @Test
    fun `a rate above zero takes no sign`() {
        assertEquals("26%", formatRatePercent(26))
    }
}

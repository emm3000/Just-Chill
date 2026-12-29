package com.emm.justchill.feature.report

import kotlin.test.Test
import kotlin.test.assertEquals

class ReportUiStateTest {

    @Test
    fun `the place in a month is kept under a key that another process can find`() {
        assertEquals("2026-11-01", ReportUiState(month = november, currentMonth = december).placeKey)
    }
}

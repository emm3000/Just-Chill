package com.emm.justchill.feature.report

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TrendsUiDataTest {

    @Test
    fun `a change in the savings rate is spoken with its direction`() {
        assertEquals("Subió 4 pts", TrendsUiData(deltaText = "4 pts", deltaIsPositive = true).deltaDescription)
        assertEquals("Bajó 4 pts", TrendsUiData(deltaText = "4 pts", deltaIsPositive = false).deltaDescription)
        assertEquals("Sin cambio, 0 pts", TrendsUiData(deltaText = "0 pts").deltaDescription)
    }

    @Test
    fun `with no earlier window there is no change to speak`() {
        assertNull(TrendsUiData(deltaText = null).deltaDescription)
    }
}

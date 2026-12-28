package com.emm.justchill.feature.category

import kotlin.test.Test
import kotlin.test.assertEquals

class MovementCountTextTest {

    @Test
    fun `none, one and several are three wordings`() {
        assertEquals("Sin movimientos", movementCountText(0))
        assertEquals("1 movimiento", movementCountText(1))
        assertEquals("2 movimientos", movementCountText(2))
    }

    @Test
    fun `thousands are grouped`() {
        assertEquals("1,204 movimientos", movementCountText(1_204))
    }
}

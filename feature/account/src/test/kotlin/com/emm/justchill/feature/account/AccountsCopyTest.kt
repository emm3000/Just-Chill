package com.emm.justchill.feature.account

import org.junit.Test
import kotlin.test.assertEquals

class AccountsCopyTest {

    @Test
    fun `one movement is told in the singular`() {
        assertEquals("1 movimiento", movementCountLine(1))
        assertEquals("2 movimientos", movementCountLine(2))
    }

    @Test
    fun `no movement is told in words`() {
        assertEquals("Sin movimientos", movementCountLine(0))
    }

    @Test
    fun `a refusal counts the movements that cause it`() {
        assertEquals(
            "No se puede borrar: 214 movimientos dicen que pagaste con Yape.",
            AccountDeletion.RefusedByMovements(214).refusalLine("Yape"),
        )
        assertEquals(
            "No se puede borrar: 1 movimiento dice que pagaste con Yape.",
            AccountDeletion.RefusedByMovements(1).refusalLine("Yape"),
        )
    }
}

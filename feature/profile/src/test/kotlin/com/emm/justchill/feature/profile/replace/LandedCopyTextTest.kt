package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.domain.shared.backup.CopySource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals

class LandedCopyTextTest {

    private val today = LocalDate(2026, Month.DECEMBER, 28)

    @Test
    fun `it names the day of the copy with what came back`() {
        assertEquals(
            "Volvió tu copia del 15 de diciembre, con 1,399 movimientos y 4 deudas",
            textOf(movements = 1_399, debts = 4),
        )
    }

    @Test
    fun `one of each is named in the singular`() {
        assertEquals("Volvió tu copia del 15 de diciembre, con 1 movimiento y 1 deuda", textOf(1, 1))
    }

    @Test
    fun `what the copy did not have is not named`() {
        assertEquals("Volvió tu copia del 15 de diciembre, con 2 movimientos", textOf(movements = 2, debts = 0))
        assertEquals("Volvió tu copia del 15 de diciembre, con 2 deudas", textOf(movements = 0, debts = 2))
        assertEquals("Volvió tu copia del 15 de diciembre", textOf(movements = 0, debts = 0))
    }

    @Test
    fun `a copy of another year says which`() {
        assertEquals(
            "Volvió tu copia del 15 de diciembre de 2025, con 2 movimientos",
            textOf(movements = 2, debts = 0, copyDay = LocalDate(2025, Month.DECEMBER, 15)),
        )
    }

    @Test
    fun `one from Drive says that this phone makes its own from now on`() {
        assertEquals(
            "Volvió tu copia del 15 de diciembre, con 2 movimientos. " +
                "Este teléfono ahora guarda sus copias en tu Drive",
            textOf(movements = 2, debts = 0, source = CopySource.Drive),
        )
    }

    private fun textOf(
        movements: Int,
        debts: Int,
        copyDay: LocalDate = LocalDate(2026, Month.DECEMBER, 15),
        source: CopySource = CopySource.File,
    ): String = LandedCopy(copyDay, today, movements, debts, source).toText()
}

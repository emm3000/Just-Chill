package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.Money
import kotlin.test.Test
import kotlin.test.assertEquals

class ReportShareTextTest {

    @Test
    fun `the current month is shared with every figure of its page to the cent`() {
        val expected: String = """
            Resumen de diciembre 2026
            Gastaste S/ 1,157.50
            S/ 142.50 menos que hace un mes

            Entró: +S/ 3,200.00
            Salió: S/ 1,157.50

            En qué se fue:
            – Comida: S/ 752.50 (65 %)
            – Transporte: S/ 400.00 (35 %)
            – Sin categoría: S/ 5.00 (< 1 %)

            Tus últimos seis meses:
            – Julio: S/ 1,640.00
            – Agosto: S/ 1,520.00
            – Septiembre: S/ 1,710.00
            – Octubre: S/ 1,480.00
            – Noviembre: S/ 1,590.00
            – Diciembre: S/ 1,157.50

            Con qué pagaste:
            – Yape: S/ 757.50 (17 movimientos)
            – Efectivo: S/ 400.00 (1 movimiento)

            — JustChill
        """.trimIndent()

        assertEquals(expected, reportShareText(decemberReport).withPlainSpaces())
    }

    @Test
    fun `each month is shared with the limit it had`() {
        val lines: List<String> = reportShareText(limitedReport).withPlainSpaces().lines()
        val title: Int = lines.indexOf("Tus últimos seis meses:")

        assertEquals(
            listOf(
                "– Agosto: S/ 1,520.00",
                "– Septiembre: S/ 1,710.00 (límite S/ 1,500)",
                "– Diciembre: S/ 1,157.50 (límite S/ 1,800)",
            ),
            listOf(lines[title + 2], lines[title + 3], lines[title + 6]),
        )
    }

    @Test
    fun `a closed month is shared with the sentence that closes it`() {
        val lines: List<String> = reportShareText(novemberReport).withPlainSpaces().lines()

        assertEquals("De cada S/ 100 que entraron, gastaste S/ 50 y te quedaron S/ 50.", lines[6])
    }

    @Test
    fun `a month with nothing noted is shared without empty sections`() {
        val expected: String = """
            Resumen de diciembre 2026
            Gastaste S/ 0.00
            S/ 142.50 menos que hace un mes

            Aún no hay nada en diciembre

            — JustChill
        """.trimIndent()

        val alone: MonthReportUi = emptyDecemberReport.copy(lastMonths = emptyList())

        assertEquals(expected, reportShareText(alone).withPlainSpaces())
    }

    @Test
    fun `a month with nothing in is shared without what came in beside what went out`() {
        val lines: List<String> = reportShareText(decemberReport.copy(income = Money.Zero)).withPlainSpaces().lines()

        assertEquals(listOf("S/ 142.50 menos que hace un mes", "", "En qué se fue:"), lines.subList(2, 5))
    }

    private fun String.withPlainSpaces(): String = replace('\u00A0', ' ')
}

package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReportShareFormatterTest {

    private val may2026 = YearMonth(2026, Month.MAY)

    @Test
    fun `ReportUiState defaults selectedType to Spend`() {
        assertEquals(TransactionType.Spend, ReportUiState(month = may2026).selectedType)
    }

    @Test
    fun `buildTopMetaText formats months-in-top label correctly`() {
        assertEquals("Top en 4 de 6 meses", ReportShareFormatter.buildTopMetaText(4, 6))
    }

    @Test
    fun `buildTopMetaText with monthsInTop equal to totalMonths`() {
        assertEquals("Top en 6 de 6 meses", ReportShareFormatter.buildTopMetaText(6, 6))
    }

    @Test
    fun `buildTopMetaText with monthsInTop zero`() {
        assertEquals("Top en 0 de 6 meses", ReportShareFormatter.buildTopMetaText(0, 6))
    }

    @Test
    fun `buildMonthShareText contains JustChill footer`() {
        val state = ReportUiState(month = may2026)
        val result = ReportShareFormatter.buildMonthShareText(state)
        assertTrue(result.contains("— JustChill"), "Footer missing from: $result")
    }

    @Test
    fun `buildMonthShareText includes singular movimiento when count is 1`() {
        val state = ReportUiState(month = may2026, movementCount = 1, averageFormatted = "S/\u00A0500")
        val result = ReportShareFormatter.buildMonthShareText(state)
        assertTrue(result.contains("1 movimiento"), "Expected singular 'movimiento' in: $result")
    }

    @Test
    fun `buildMonthShareText includes plural movimientos when count is not 1`() {
        val state = ReportUiState(month = may2026, movementCount = 5, averageFormatted = "S/\u00A0200")
        val result = ReportShareFormatter.buildMonthShareText(state)
        assertTrue(result.contains("5 movimientos"), "Expected plural 'movimientos' in: $result")
    }

    @Test
    fun `buildMonthShareText caps a tiny-base percent at the more-than label`() {
        val state = ReportUiState(
            month = may2026,
            comparisonAmountFormatted = "S/\u00A0712",
            comparisonPercent = 44499,
            comparisonText = "vs Abril",
            comparisonDirectionUp = true,
        )
        val result: String = ReportShareFormatter.buildMonthShareText(state)
        assertTrue(result.contains("S/\u00A0712 · más de 999% vs"), "Capped percent missing from: $result")
    }

    @Test
    fun `buildMonthShareText writes an unchanged month without an arrow`() {
        val state = ReportUiState(
            month = may2026,
            comparisonAmountFormatted = "${CURRENCY_PREFIX}0",
            comparisonPercent = 0,
            comparisonText = "vs Abril",
            comparisonDirectionUp = null,
        )
        val result: String = ReportShareFormatter.buildMonthShareText(state)
        assertTrue(result.lines().contains("${CURRENCY_PREFIX}0 · 0% vs Abril"), "Arrowless line missing from: $result")
    }

    @Test
    fun `buildTrendsShareText contains JustChill footer`() {
        val state = ReportUiState(month = may2026)
        val result = ReportShareFormatter.buildTrendsShareText(state)
        assertTrue(result.contains("— JustChill"), "Footer missing from: $result")
    }

    @Test
    fun `buildTrendsShareText includes savings rate percent`() {
        val state = ReportUiState(
            month = may2026,
            trends = TrendsUiData(savingsRatePercent = 35),
        )
        val result = ReportShareFormatter.buildTrendsShareText(state)
        assertTrue(result.contains("35%"), "Expected rate '35%' in: $result")
    }

    @Test
    fun `a deficit is shared with the minus sign the screen draws`() {
        val state: ReportUiState = ReportUiState(month = may2026, trends = TrendsUiData(savingsRatePercent = -12))

        val result: String = ReportShareFormatter.buildTrendsShareText(state)

        assertTrue(result.lines().contains("Tasa de ahorro: −12%"), "Expected the minus sign in: $result")
    }

    @Test
    fun `a period with nothing in is shared without a rate`() {
        val state: ReportUiState = ReportUiState(month = may2026, trends = TrendsUiData(savingsRatePercent = null))

        val result: String = ReportShareFormatter.buildTrendsShareText(state)

        assertTrue(result.lines().contains("Tasa de ahorro: Sin ingresos"), "Expected no rate in: $result")
    }

    @Test
    fun `buildTrendsShareText signs the delta itself, since plain text has no arrow icon`() {
        val worse = ReportUiState(
            month = may2026,
            trends = TrendsUiData(savingsRatePercent = 20, deltaText = "10 pts", deltaIsPositive = false),
        )
        val better = ReportUiState(
            month = may2026,
            trends = TrendsUiData(savingsRatePercent = 40, deltaText = "10 pts", deltaIsPositive = true),
        )

        assertTrue(
            ReportShareFormatter.buildTrendsShareText(worse).contains("(↓ 10 pts vs. 6 meses previos)"),
            "Expected a down arrow in: ${ReportShareFormatter.buildTrendsShareText(worse)}",
        )
        assertTrue(
            ReportShareFormatter.buildTrendsShareText(better).contains("(↑ 10 pts vs. 6 meses previos)"),
            "Expected an up arrow in: ${ReportShareFormatter.buildTrendsShareText(better)}",
        )
    }

    @Test
    fun `buildTrendsShareText writes an unchanged delta with no arrow`() {
        val state: ReportUiState = ReportUiState(
            month = may2026,
            trends = TrendsUiData(savingsRatePercent = 30, deltaText = "0 pts", deltaIsPositive = null),
        )

        val result: String = ReportShareFormatter.buildTrendsShareText(state)

        assertTrue(
            result.contains("Tasa de ahorro: 30% (0 pts vs. 6 meses previos)"),
            "Expected no arrow in: $result",
        )
    }

    @Test
    fun `buildTrendsShareText omits the delta entirely when there is no baseline`() {
        val state = ReportUiState(month = may2026, trends = TrendsUiData(savingsRatePercent = 20, deltaText = null))
        val result = ReportShareFormatter.buildTrendsShareText(state)
        assertTrue(!result.contains("6 meses previos"), "Unexpected comparison in: $result")
    }

    @Test
    fun `buildTrendsShareText omits Mayores gastos section when topExpenses is empty`() {
        val state = ReportUiState(
            month = may2026,
            trends = TrendsUiData(topExpenses = emptyList()),
        )
        val result = ReportShareFormatter.buildTrendsShareText(state)
        assertTrue(!result.contains("Mayores gastos"), "Unexpected 'Mayores gastos' in: $result")
    }
}

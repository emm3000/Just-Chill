package com.emm.justchill.feature.report

import com.emm.justchill.core.presentation.format.formatNeutral

data class TrendsUiData(
    val isLoaded: Boolean = false,
    val savingsRatePercent: Long? = null,
    val deltaText: String? = null,
    val deltaIsPositive: Boolean? = null,
    val contextSentence: String = "",
    val monthlyBars: List<MonthlyBarItem> = emptyList(),
    val averageIncomeFormatted: String = formatNeutral("0"),
    val averageExpenseFormatted: String = formatNeutral("0"),
    val topExpenses: List<TopCategoryItem> = emptyList(),
    val isEarlyState: Boolean = false,
) {

    val isSavingsRateDeficit: Boolean
        get() = savingsRatePercent != null && savingsRatePercent < 0

    val savingsRateText: String
        get() = savingsRatePercent?.let(::formatRatePercent) ?: "Sin ingresos"

    val deltaDescription: String?
        get() = deltaText?.let { text ->
            when (deltaIsPositive) {
                true -> "Subió $text"
                false -> "Bajó $text"
                null -> "Sin cambio, $text"
            }
        }
}

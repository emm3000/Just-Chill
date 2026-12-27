package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.mvi.UiState

data class ReportUiState(
    val month: YearMonth,
    val isCurrentMonth: Boolean = false,
    val selectedType: TransactionType = TransactionType.Spend,
    val selectedTab: ReportTab = ReportTab.Month,
    val isLoaded: Boolean = false,
    val totalFormatted: String = formatNeutral("0.00"),
    val comparisonText: String? = null,
    val comparisonDirectionUp: Boolean? = null,
    val comparisonIsPositive: Boolean? = null,
    val comparisonAmountFormatted: String? = null,
    val comparisonExactFormatted: String? = null,
    val comparisonPercent: Int = 0,
    val shares: List<CategoryShare> = emptyList(),
    val isEmpty: Boolean = false,
    val isMonthEmpty: Boolean = false,
    val movementCount: Int = 0,
    val averageFormatted: String = formatNeutral("0"),
    val trends: TrendsUiData = TrendsUiData(),
    val showMonthSheet: Boolean = false,
) : UiState {

    val sentence: String
        get() = monthSentence(this)

    val canShare: Boolean
        get() = when (selectedTab) {
            ReportTab.Month -> true
            ReportTab.Trends -> trends.isLoaded
        }

    val comparisonValueText: String?
        get() = comparisonAmountFormatted?.let { comparisonValueText(it, comparisonPercent) }

    val comparisonValueDescription: String?
        get() = comparisonAmountFormatted?.let {
            comparisonValueDescription(
                it,
                comparisonPercent,
                comparisonDirectionUp,
            )
        }
}

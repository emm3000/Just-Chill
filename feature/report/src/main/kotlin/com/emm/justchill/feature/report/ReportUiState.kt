package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.month.pickableMonths
import com.emm.justchill.core.presentation.mvi.UiState

data class ReportUiState(
    val month: YearMonth,
    val currentMonth: YearMonth,
    val page: ReportPage = ReportPage.Loading,
    val isMonthSheetOpen: Boolean = false,
    val firstMonth: YearMonth? = null,
) : UiState {

    val placeKey: String
        get() = month.startInclusiveDay()

    val pickableMonths: List<YearMonth>
        get() {
            val first: YearMonth = firstMonth ?: return emptyList()
            return pickableMonths(firstMonth = first, shownMonth = month, currentMonth = currentMonth)
        }
}

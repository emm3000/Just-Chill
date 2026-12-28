package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.mvi.UiState

data class ReportUiState(
    val month: YearMonth,
    val currentMonth: YearMonth,
    val page: ReportPage = ReportPage.Loading,
    val isRetrying: Boolean = false,
    val isMonthSheetOpen: Boolean = false,
) : UiState

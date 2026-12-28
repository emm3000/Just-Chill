package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface ReportIntent : UiIntent {
    data object ScreenShown : ReportIntent
    data object ScreenHidden : ReportIntent
    data object RetryClicked : ReportIntent
    data object ShareClicked : ReportIntent
    data object MonthTitleClicked : ReportIntent
    data object MonthSheetDismissed : ReportIntent
    data class MonthSelected(val month: YearMonth) : ReportIntent
}

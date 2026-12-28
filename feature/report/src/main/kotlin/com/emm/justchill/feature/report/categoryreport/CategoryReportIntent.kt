package com.emm.justchill.feature.report.categoryreport

import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface CategoryReportIntent : UiIntent {
    data object ScreenShown : CategoryReportIntent
    data object RetryClicked : CategoryReportIntent
}

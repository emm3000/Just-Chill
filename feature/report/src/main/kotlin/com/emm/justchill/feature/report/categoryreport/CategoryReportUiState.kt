package com.emm.justchill.feature.report.categoryreport

import com.emm.justchill.core.presentation.mvi.UiState

data class CategoryReportUiState(val openedAs: String, val page: CategoryReportPage = CategoryReportPage.Loading) :
    UiState {

    val title: String
        get() = (page as? CategoryReportPage.Loaded)?.report?.name ?: openedAs
}

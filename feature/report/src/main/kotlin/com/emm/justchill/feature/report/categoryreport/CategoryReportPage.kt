package com.emm.justchill.feature.report.categoryreport

sealed interface CategoryReportPage {
    data object Loading : CategoryReportPage

    data object Unreadable : CategoryReportPage

    data object DeletedCategory : CategoryReportPage

    data class Loaded(val report: CategoryReportUi, val hasFailedRead: Boolean = false) : CategoryReportPage
}

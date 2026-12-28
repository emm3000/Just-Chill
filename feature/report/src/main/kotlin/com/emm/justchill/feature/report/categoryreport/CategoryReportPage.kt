package com.emm.justchill.feature.report.categoryreport

import com.emm.justchill.feature.report.ReportFreshness

sealed interface CategoryReportPage {
    data object Loading : CategoryReportPage

    data class Failed(val isRetrying: Boolean = false) : CategoryReportPage

    data object DeletedCategory : CategoryReportPage

    data class Loaded(val report: CategoryReportUi, val freshness: ReportFreshness = ReportFreshness.UpToDate) :
        CategoryReportPage
}

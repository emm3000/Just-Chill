package com.emm.justchill.feature.report

sealed interface ReportPage {

    data object Loading : ReportPage

    data class Failed(val isRetrying: Boolean = false) : ReportPage

    data object EmptyLedger : ReportPage

    data class Loaded(val report: MonthReportUi, val freshness: ReportFreshness = ReportFreshness.UpToDate) :
        ReportPage
}

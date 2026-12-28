package com.emm.justchill.feature.report

sealed interface ReportPage {

    data object Loading : ReportPage

    data object Failed : ReportPage

    data object EmptyLedger : ReportPage

    data class Loaded(val report: MonthReportUi, val isOutdated: Boolean = false) : ReportPage
}

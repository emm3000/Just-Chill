package com.emm.justchill.feature.report

sealed interface ReportPage {

    data object Loading : ReportPage

    data object Unreadable : ReportPage

    data object EmptyLedger : ReportPage

    data class Loaded(val report: MonthReportUi, val hasFailedRead: Boolean = false) : ReportPage
}

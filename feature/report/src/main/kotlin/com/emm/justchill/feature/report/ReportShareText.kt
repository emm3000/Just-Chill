package com.emm.justchill.feature.report

import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.presentation.format.monthYearLabel
import com.emm.justchill.core.presentation.format.positiveMoneyFormatted

internal fun reportShareText(report: MonthReportUi): String = listOf(
    listOfNotNull(
        "Resumen de ${report.month.monthYearLabel().lowercase()}",
        "${report.spendLabel} ${report.spend.unsignedFormatted()}",
        report.differenceText,
    ),
    incomeAndSpendLines(report),
    section(ReportCopy.CATEGORIES, report.categories) { category: CategorySpendUi ->
        "${category.name}: ${category.spend.unsignedFormatted()} (${category.percentText})"
    },
    section(report.lastMonthsTitle, report.comparedMonths) { lastMonth: MonthSpendUi ->
        "${lastMonth.month.monthLabel()}: ${lastMonth.spend.unsignedFormatted()}"
    },
    section(ReportCopy.ACCOUNTS, report.accounts) { account: AccountSpendUi ->
        "${account.name}: ${account.spend.unsignedFormatted()} (${account.countText})"
    },
    listOf("— JustChill"),
)
    .filter(List<String>::isNotEmpty)
    .joinToString(separator = "\n\n") { lines: List<String> -> lines.joinToString(separator = "\n") }

private fun incomeAndSpendLines(report: MonthReportUi): List<String> = when {
    !report.hasMovements -> listOf(report.emptyMonthTitle)

    report.hasIncome -> listOfNotNull(
        "${ReportCopy.INCOME}: ${report.income.positiveMoneyFormatted()}",
        "${ReportCopy.SPEND}: ${report.spend.unsignedFormatted()}",
        report.closingText,
    )

    else -> emptyList()
}

private fun <T> section(title: String, rows: List<T>, line: (T) -> String): List<String> =
    if (rows.isEmpty()) emptyList() else listOf("$title:") + rows.map { row: T -> "– ${line(row)}" }

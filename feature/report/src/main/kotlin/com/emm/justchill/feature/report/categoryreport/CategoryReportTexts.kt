package com.emm.justchill.feature.report.categoryreport

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.titlecaseFirstChar
import com.emm.justchill.feature.report.MonthSpendUi
import com.emm.justchill.feature.report.MonthTiming
import com.emm.justchill.feature.report.differenceText
import com.emm.justchill.feature.report.lastMonthsTitle
import com.emm.justchill.feature.report.percentText
import com.emm.justchill.feature.report.reportTitle
import com.emm.justchill.feature.report.whenComparable
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus

internal val CategoryReportUi.monthTitle: String
    get() = reportTitle(month, currentMonth = YearMonth.of(today))

internal val CategoryReportUi.spendLabel: String
    get() = "En ${monthTitle.lowercase()}"

internal val CategoryReportUi.explanation: String?
    get() = listOfNotNull(
        wholePercentOfMonth?.let { percent: Int -> "${percentText(percent)} de lo que gastaste." },
        differenceWithMonthBefore?.let { difference: Money -> "${differenceText(difference, month, timing)}." },
    ).joinToString(separator = " ").ifEmpty { null }

internal val CategoryReportUi.comparedMonths: List<MonthSpendUi>
    get() = lastMonths.whenComparable()

internal val CategoryReportUi.lastMonthsTitle: String
    get() = lastMonthsTitle(count = comparedMonths.size, shownMonth = month, timing = timing)

internal val CategoryReportUi.noMovementsText: String
    get() = when (timing) {
        MonthTiming.Current -> "Aún no hay gastos aquí en ${monthTitle.lowercase()}."
        MonthTiming.Closed, MonthTiming.Ahead -> "No hay gastos aquí en ${monthTitle.lowercase()}."
    }

internal fun CategoryMovementUi.title(categoryName: String): String = note.ifBlank { categoryName }

internal fun CategoryMovementUi.dayAndAccount(today: LocalDate): String {
    val day: String = when (date) {
        today -> "Hoy"
        today.minus(1, DateTimeUnit.DAY) -> "Ayer"
        else -> "${SpanishDateFormat.fullWeekday(date.dayOfWeek.isoDayNumber).titlecaseFirstChar()} ${date.day}"
    }
    return "$day · $accountName"
}

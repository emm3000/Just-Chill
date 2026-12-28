package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.YearMonth

enum class MonthTiming {
    Closed,
    Current,
    Ahead,
}

internal fun YearMonth.timingFrom(currentMonth: YearMonth): MonthTiming = when {
    this < currentMonth -> MonthTiming.Closed
    this > currentMonth -> MonthTiming.Ahead
    else -> MonthTiming.Current
}

internal fun MonthReportUi.asOf(currentMonth: YearMonth): MonthReportUi {
    val newTiming: MonthTiming = month.timingFrom(currentMonth)
    if (newTiming == timing) return this

    val isClosed: Boolean = newTiming == MonthTiming.Closed
    return copy(
        timing = newTiming,
        differenceWithMonthBefore = if (isClosed) lastMonths.wholeDifferenceWithMonthBefore(month) else null,
    )
}

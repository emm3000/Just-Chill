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

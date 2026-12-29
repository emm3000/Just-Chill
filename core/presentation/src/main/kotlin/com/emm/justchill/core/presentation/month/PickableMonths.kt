package com.emm.justchill.core.presentation.month

import com.emm.justchill.core.domain.shared.YearMonth

fun pickableMonths(firstMonth: YearMonth, shownMonth: YearMonth, currentMonth: YearMonth): List<YearMonth> {
    val earliest: YearMonth = minOf(firstMonth, shownMonth, currentMonth)
    val latest: YearMonth = maxOf(shownMonth, currentMonth)
    return generateSequence(earliest, YearMonth::next).takeWhile { month: YearMonth -> month <= latest }.toList()
}

package com.emm.justchill.core.presentation.format

import com.emm.justchill.core.domain.shared.YearMonth

private const val ABBREV_LENGTH = 3

fun YearMonth.monthYearLabel(): String = SpanishDateFormat.monthYear(year, month).titlecaseFirstChar()

fun YearMonth.monthLabel(): String = SpanishDateFormat.fullMonth(month).titlecaseFirstChar()

fun YearMonth.monthAbbrevLabel(): String = SpanishDateFormat.shortMonth(month).take(ABBREV_LENGTH).titlecaseFirstChar()

fun YearMonth.monthChipLabel(currentMonth: YearMonth): String =
    if (year == currentMonth.year) monthAbbrevLabel() else "${monthAbbrevLabel()} $year"

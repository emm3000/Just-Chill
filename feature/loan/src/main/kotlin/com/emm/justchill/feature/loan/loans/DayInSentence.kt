package com.emm.justchill.feature.loan.loans

import com.emm.justchill.core.presentation.format.SpanishDateFormat
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

internal fun dayInSentence(date: LocalDate, today: LocalDate): String = when {
    date == today -> "hoy"
    date == today.minus(1, DateTimeUnit.DAY) -> "ayer"
    date.year == today.year -> "el ${date.day} de ${SpanishDateFormat.fullMonth(date.month)}"
    else -> "el ${SpanishDateFormat.longDate(date)}"
}

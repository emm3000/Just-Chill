package com.emm.justchill.core.presentation.format

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus

fun LocalDate.writtenDay(today: LocalDate): String {
    val weekday: String = SpanishDateFormat.fullWeekday(dayOfWeek.isoDayNumber).titlecaseFirstChar()
    val dayAndMonth: String = "$weekday $day de ${SpanishDateFormat.fullMonth(month)}"
    return when {
        this == today -> "Hoy"
        this == today.minus(1, DateTimeUnit.DAY) -> "Ayer"
        year == today.year -> dayAndMonth
        else -> "$dayAndMonth de $year"
    }
}

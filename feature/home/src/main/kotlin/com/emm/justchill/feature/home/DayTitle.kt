package com.emm.justchill.feature.home

import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.titlecaseFirstChar
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus

internal fun dayTitle(date: LocalDate, today: LocalDate): String {
    val weekdayAndDay: String = "${SpanishDateFormat.fullWeekday(date.dayOfWeek.isoDayNumber)} ${date.day}"
    return when (date) {
        today -> "Hoy"
        today.minus(1, DateTimeUnit.DAY) -> "Ayer, $weekdayAndDay"
        else -> weekdayAndDay.titlecaseFirstChar()
    }
}

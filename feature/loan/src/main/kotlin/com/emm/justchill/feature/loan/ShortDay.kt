package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.format.SpanishDateFormat
import kotlinx.datetime.LocalDate

internal fun shortDay(date: LocalDate, today: LocalDate): String {
    val day: String = SpanishDateFormat.dayShortMonth(date)
    return if (date.year == today.year) day else "$day ${date.year}"
}

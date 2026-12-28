package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.presentation.format.SpanishDateFormat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil

data class CopyMoment(val takenAt: LocalDateTime, val today: LocalDate) {

    val daysAgo: Int
        get() = takenAt.date.daysUntil(today).coerceAtLeast(0)
}

internal fun CopyMoment.ofWhen(): String = when (daysAgo) {
    0 -> "de hoy ${takenAt.atHour()}"
    1 -> "de ayer ${takenAt.atHour()}"
    else -> "del ${dayText()}"
}

internal fun CopyMoment.dayText(): String {
    val day = "${takenAt.date.day} de ${SpanishDateFormat.fullMonth(takenAt.month)}"
    return if (takenAt.year == today.year) day else "$day de ${takenAt.year}"
}

private fun LocalDateTime.atHour(): String {
    val article: String = if (hour == 1) "a la" else "a las"
    return "$article $hour:${minute.toString().padStart(2, '0')}"
}

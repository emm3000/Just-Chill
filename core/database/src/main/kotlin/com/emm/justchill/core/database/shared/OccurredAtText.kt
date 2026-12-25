package com.emm.justchill.core.database.shared

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format
import kotlinx.datetime.format.char

private val storageFormat = LocalDateTime.Format {
    date(LocalDate.Formats.ISO)
    char('T')
    hour()
    char(':')
    minute()
    char(':')
    second()
}

internal fun LocalDateTime.toOccurredAtText(): String = format(storageFormat)

internal fun String.toOccurredAtOrNull(): LocalDateTime? = try {
    LocalDateTime.parse(this)
} catch (_: IllegalArgumentException) {
    null
}

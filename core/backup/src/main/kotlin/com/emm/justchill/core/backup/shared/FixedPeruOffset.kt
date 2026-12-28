package com.emm.justchill.core.backup.shared

import kotlinx.datetime.DateTimeArithmeticException
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

private val fixedPeruOffset: UtcOffset = UtcOffset(hours = -5)
private val fixedPeruZone: TimeZone = fixedPeruOffset.asTimeZone()

internal fun LocalDateTime.toFixedPeruEpochMillis(): Long = toInstant(fixedPeruOffset).toEpochMilliseconds()

internal fun localDateTimeFromFixedPeru(epochMillis: Long): LocalDateTime? {
    val local = try {
        Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(fixedPeruZone)
    } catch (_: DateTimeArithmeticException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
    return local?.takeIf { it.year in STORABLE_YEARS }
}

private val STORABLE_YEARS = 1..9999

package com.emm.justchill.core.domain.shared.backup.cloud

import kotlin.time.Instant

fun Iterable<Instant>.hasCopyFromAnotherPhone(settledUntil: Long?): Boolean =
    settledUntil != null && any { takenAt: Instant -> takenAt.epochSeconds > settledUntil.toCopySeconds() }

fun Instant.isCopyTakenAt(epochMillis: Long): Boolean = epochSeconds == epochMillis.toCopySeconds()

private fun Long.toCopySeconds(): Long = Instant.fromEpochMilliseconds(this).epochSeconds

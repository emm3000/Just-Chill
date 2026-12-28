package com.emm.justchill.feature.loan

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlin.time.Clock
import kotlin.time.Instant

val today: LocalDate = LocalDate(2026, Month.DECEMBER, 28)

val lima: TimeZone = TimeZoneContext.System.get("America/Lima")

val noonInLima: Clock = object : Clock {
    override fun now(): Instant = Instant.parse("2026-08-10T17:00:00Z")
}

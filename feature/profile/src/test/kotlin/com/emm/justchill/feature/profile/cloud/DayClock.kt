package com.emm.justchill.feature.profile.cloud

import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Instant

internal class DayClock(private val today: StateFlow<LocalDate>) : Clock {

    override fun now(): Instant {
        val day: LocalDate = today.value
        return LocalDateTime(day.year, day.month, day.day, hour = 20, minute = 0).toInstant(TimeZone.UTC)
    }
}

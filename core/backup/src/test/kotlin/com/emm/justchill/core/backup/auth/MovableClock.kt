package com.emm.justchill.core.backup.auth

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

internal class MovableClock(@Volatile private var now: Instant) : Clock {

    fun moveBy(duration: Duration) {
        now += duration
    }

    override fun now(): Instant = now
}

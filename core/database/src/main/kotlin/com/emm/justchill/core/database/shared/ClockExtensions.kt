package com.emm.justchill.core.database.shared

import kotlin.time.Clock

internal fun Clock.nowMillis(): Long = now().toEpochMilliseconds()

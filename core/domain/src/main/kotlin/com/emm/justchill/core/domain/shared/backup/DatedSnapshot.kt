package com.emm.justchill.core.domain.shared.backup

import kotlin.time.Instant

data class DatedSnapshot(val exportedAt: Instant, val content: LocalSnapshot, val unreadRows: Int)

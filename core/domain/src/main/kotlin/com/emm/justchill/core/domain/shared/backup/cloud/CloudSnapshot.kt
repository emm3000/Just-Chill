package com.emm.justchill.core.domain.shared.backup.cloud

import kotlinx.datetime.LocalDateTime
import kotlin.time.Instant

data class CloudSnapshot(
    val userId: String,
    val fileName: String,
    val takenAt: Instant,
    val takenAtLocalTime: LocalDateTime,
)

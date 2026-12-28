package com.emm.justchill.core.domain.category

import kotlinx.datetime.LocalDateTime
import kotlin.time.Instant

data class CategoryUsage(
    val category: Category,
    val createdAt: Instant,
    val timesUsed: Int,
    val lastUsedAt: LocalDateTime?,
    val lastSavedAt: Instant?,
    val latestMovementAt: LocalDateTime?,
)

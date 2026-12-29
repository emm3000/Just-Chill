package com.emm.justchill.core.domain.shared.backup

import kotlin.time.Instant

interface BackupPruner {

    suspend fun prune(): BackupPruneReport
}

data class BackupPruneReport(
    val foundTakenAt: List<Instant>,
    val kept: Int,
    val deleted: Int,
    val failedDeletes: List<String>,
)

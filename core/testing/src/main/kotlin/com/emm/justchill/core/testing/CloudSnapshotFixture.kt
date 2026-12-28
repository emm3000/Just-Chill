package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

fun cloudSnapshotTakenAt(takenAt: LocalDateTime, userId: String = "ana"): CloudSnapshot = CloudSnapshot(
    userId = userId,
    fileName = "backup-v6-$takenAt.json",
    takenAt = takenAt.toInstant(TimeZone.UTC),
    takenAtLocalTime = takenAt,
)

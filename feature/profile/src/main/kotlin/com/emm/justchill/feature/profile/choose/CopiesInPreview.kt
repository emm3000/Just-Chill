package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

internal val todayInPreview: LocalDate = LocalDate(2026, Month.DECEMBER, 27)

internal val copiesInPreview: List<CloudSnapshot> = listOf(
    LocalDateTime(2026, Month.DECEMBER, 27, 9, 12),
    LocalDateTime(2026, Month.DECEMBER, 26, 21, 40),
    LocalDateTime(2026, Month.DECEMBER, 25, 22, 5),
    LocalDateTime(2026, Month.DECEMBER, 20, 19, 33),
    LocalDateTime(2026, Month.NOVEMBER, 30, 23, 14),
).map { takenAt: LocalDateTime ->
    CloudSnapshot(
        userId = "ana",
        fileName = "backup-v6-$takenAt.json",
        takenAt = takenAt.toInstant(TimeZone.UTC),
        takenAtLocalTime = takenAt,
    )
}

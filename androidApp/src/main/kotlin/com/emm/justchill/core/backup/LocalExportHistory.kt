package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.russhwolf.settings.Settings
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

class LocalExportHistory(private val settings: Settings, private val clock: Clock, private val timeZone: TimeZone) :
    ExportHistory {

    override fun daysSinceLastExport(today: LocalDate): Int? {
        val exportedAt: Long = settings.getLong(KEY_LAST_EXPORT_AT, NEVER)
        if (exportedAt == NEVER) return null
        val exportDay = Instant.fromEpochMilliseconds(exportedAt).toLocalDateTime(timeZone).date
        return exportDay.daysUntil(today).coerceAtLeast(0)
    }

    override fun recordExport() = settings.putLong(KEY_LAST_EXPORT_AT, clock.now().toEpochMilliseconds())

    private companion object {
        const val NEVER = -1L
        const val KEY_LAST_EXPORT_AT = "last_local_export_at"
    }
}

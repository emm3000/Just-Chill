package com.emm.justchill.core.backup

import android.content.SharedPreferences
import androidx.core.content.edit
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

class LocalExportHistory(
    private val preferences: SharedPreferences,
    private val clock: Clock,
    private val timeZone: TimeZone,
) : ExportHistory {

    override fun daysSinceLastExport(today: LocalDate): Int? {
        val exportedAt: Long = preferences.getLong(KEY_LAST_EXPORT_AT, NEVER)
        if (exportedAt == NEVER) return null
        val exportDay = Instant.fromEpochMilliseconds(exportedAt).toLocalDateTime(timeZone).date
        return exportDay.daysUntil(today).coerceAtLeast(0)
    }

    override fun recordExport(): Unit = preferences.edit {
        putLong(KEY_LAST_EXPORT_AT, clock.now().toEpochMilliseconds())
    }

    private companion object {
        const val NEVER = -1L
        const val KEY_LAST_EXPORT_AT = "last_local_export_at"
    }
}

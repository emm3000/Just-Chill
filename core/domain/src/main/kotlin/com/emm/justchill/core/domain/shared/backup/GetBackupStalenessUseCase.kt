package com.emm.justchill.core.domain.shared.backup

import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

const val BACKUP_STALE_AFTER_DAYS: Int = 3

data class BackupStaleness(val daysSinceLastBackup: Int, val isStale: Boolean)

class GetBackupStalenessUseCase(
    private val backupRepository: BackupRepository,
    private val isLedgerUntouched: CheckUntouchedLedgerUseCase,
    private val clock: Clock,
    private val timeZone: TimeZone,
) {

    suspend operator fun invoke(mark: BackupMark): BackupStaleness {
        val now: Instant = clock.now()
        val today: LocalDate = now.toLocalDateTime(timeZone).date
        val lastBackupDay: LocalDate = Instant.fromEpochMilliseconds(mark.snapshotTakenAt)
            .toLocalDateTime(timeZone).date

        val days: Int = lastBackupDay.daysUntil(today).coerceAtLeast(0)

        val stale: Boolean = days > BACKUP_STALE_AFTER_DAYS &&
            hasLocalChangesSince(backupRepository.latestLocalChangeAt(), mark) &&
            !isLedgerUntouched()

        return BackupStaleness(daysSinceLastBackup = days, isStale = stale)
    }
}

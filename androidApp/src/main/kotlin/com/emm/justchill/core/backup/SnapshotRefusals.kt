package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.hasLocalChangesSince
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

internal class SnapshotRefusals(
    private val metadata: BackupMetadataStore,
    private val record: BackupRecord,
    private val backupRepository: BackupRepository,
    private val isLedgerUntouched: CheckUntouchedLedgerUseCase,
    private val firstUploadWait: FirstUploadWait,
    private val clock: Clock,
    private val timeZone: TimeZone,
    private val logger: DiagnosticsLogger,
) {

    suspend fun beforeTheLock(userId: String, manual: Boolean): SnapshotOutcome? = when {
        metadata.destinationDisclosedAt(userId) == null -> {
            logger.warn(
                "backup cycle refused: this device has not disclosed to this account that its whole " +
                    "ledger, including rows written under a previous account, goes into this " +
                    "account's backup. Nothing is exported or uploaded until the notice in Ajustes is accepted.",
            )
            SnapshotOutcome.DestinationUndisclosed
        }

        !manual && !isDue(userId) -> SnapshotOutcome.NotDue

        else -> null
    }

    suspend fun underTheLock(userId: String, manual: Boolean): SnapshotOutcome? =
        beforeTheLock(userId, manual) ?: when {
            isLedgerUntouched() -> SnapshotOutcome.LedgerUntouched
            firstUploadWait.isNeededFor(userId) -> SnapshotOutcome.CopiesUndecided
            else -> null
        }

    private suspend fun isDue(userId: String): Boolean = when {
        record.isDeleteInFlight(userId) -> false
        hasFailedLastTry(userId) -> true
        else -> backupRepository.isDueToday(metadata.mark(userId), clock.now(), timeZone)
    }

    private fun hasFailedLastTry(userId: String): Boolean = metadata.failureState(userId).consecutiveFailures > 0
}

private suspend fun BackupRepository.isDueToday(mark: BackupMark?, now: Instant, timeZone: TimeZone): Boolean =
    hasLocalChangesSince(latestLocalChangeAt(), mark) &&
        !alreadyBackedUpOn(mark?.recordedAt, now, timeZone)

private fun alreadyBackedUpOn(recordedAt: Long?, now: Instant, timeZone: TimeZone): Boolean =
    recordedAt != null && timeZone.dayOf(Instant.fromEpochMilliseconds(recordedAt)) == timeZone.dayOf(now)

private fun TimeZone.dayOf(instant: Instant): LocalDate = instant.toLocalDateTime(this).date

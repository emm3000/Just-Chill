package com.emm.justchill.core.backup.drive

import com.emm.justchill.core.backup.shared.ioDispatcher
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import com.emm.justchill.core.domain.shared.backup.DriveCopyName
import com.emm.justchill.core.domain.shared.backup.LedgerCopier
import com.emm.justchill.core.domain.shared.backup.RetentionCandidate
import com.emm.justchill.core.domain.shared.backup.SnapshotRetention
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

class DriveLedgerCopier(
    private val availability: BackupAvailability,
    private val memory: DriveCopyMemory,
    private val snapshots: SnapshotStore,
    private val isUntouched: CheckUntouchedLedgerUseCase,
    private val backups: BackupRepository,
    private val drive: DriveCopies,
    private val clock: Clock,
    private val zone: TimeZone,
    private val appVersion: String,
    private val logger: DiagnosticsLogger,
) : LedgerCopier {

    private val oneAtATime = Mutex()

    private val canCopy: Boolean
        get() = availability.isAvailable && memory.isOn

    override suspend fun isCopyPending(): Boolean = canCopy && hasChangedSinceLastCopy() && !isUntouched()

    override suspend fun copyIfPending(): Unit = rememberingFailure { if (isCopyPending()) copy() }

    override suspend fun copyNow(): Unit = rememberingFailure { if (canCopy && !isUntouched()) copy() }

    private suspend fun hasChangedSinceLastCopy(): Boolean {
        val changedAt: Long = snapshots.latestLocalChangeAt() ?: return false
        val readAt: Instant? = memory.ledgerReadAt
        return readAt == null || readAt > clock.now() || changedAt >= readAt.toEpochMilliseconds()
    }

    private suspend fun rememberingFailure(work: suspend () -> Unit): Unit = oneAtATime.withLock {
        try {
            withContext(ioDispatcher) { work() }
        } catch (e: DomainException) {
            memory.recordFailure(e.asDriveCopyFailure())
            reportDefect(e)
            throw e
        }
    }

    private suspend fun copy() {
        val readAt: Instant = clock.now()
        val ledger: String = backups.exportToJson(readAt.toEpochMilliseconds(), appVersion)
        drive.save(DriveCopyName(memory.phoneCode, readAt).text, ledger.compressed())
        memory.recordCopy(readAt)
        try {
            deleteExpiredCopies(readAt)
        } catch (e: DomainException) {
            reportDefect(e)
        }
    }

    private suspend fun deleteExpiredCopies(now: Instant) {
        val copies: List<DriveCopy> = drive.all()
        val ofThisPhone: List<RetentionCandidate> = copies.mapNotNull { copy: DriveCopy -> candidateOrNull(copy) }
        val expired: List<String> = SnapshotRetention.expired(ofThisPhone, now, zone)
        copies.filter { copy: DriveCopy -> copy.id in expired }.forEach { copy: DriveCopy -> drive.delete(copy) }
    }

    private fun candidateOrNull(copy: DriveCopy): RetentionCandidate? {
        val name: DriveCopyName? = DriveCopyName.parse(copy.name)
        if (name?.phoneCode != memory.phoneCode) return null
        return RetentionCandidate(copy.id, name.takenAt.toEpochMilliseconds())
    }

    private fun reportDefect(failure: DomainException) {
        if (failure.isDefect) logger.warn("A copy to Drive failed", failure)
    }
}

private fun DomainException.asDriveCopyFailure(): DriveCopyFailure = when (this) {
    is DomainException.NoNetwork -> DriveCopyFailure.NoNetwork

    is DomainException.DriveAccessLost -> DriveCopyFailure.AccessLost

    is DomainException.DriveFull -> DriveCopyFailure.DriveFull

    is DomainException.Unknown,
    is DomainException.SerializationError,
    is DomainException.DatabaseReadError,
    is DomainException.DatabaseError,
    is DomainException.NotFound,
    is DomainException.UndoRefused,
    is DomainException.ValidationError,
    -> DriveCopyFailure.Unknown
}

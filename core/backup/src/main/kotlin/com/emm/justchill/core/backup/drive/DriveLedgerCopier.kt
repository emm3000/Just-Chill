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
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.backup.lastReadingThatCounts
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant

class DriveLedgerCopier(
    private val availability: BackupAvailability,
    private val memory: DriveCopyMemory,
    private val snapshots: SnapshotStore,
    private val isUntouched: CheckUntouchedLedgerUseCase,
    private val backups: BackupRepository,
    private val drive: DriveCopies,
    private val cleanUp: DriveCleanUp,
    private val clock: Clock,
    private val appVersion: String,
    private val logger: DiagnosticsLogger,
) : LedgerCopier {

    private val oneAtATime: Mutex = Mutex()

    private val copying: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isCopying: StateFlow<Boolean> = copying.asStateFlow()

    private val canCopy: Boolean
        get() = availability.isAvailable && memory.isOn

    override suspend fun isCopyPending(): Boolean = canCopy && hasChangedSinceLastCopy() && !isUntouched()

    override suspend fun copyIfPending(): Unit = rememberingFailure { if (isCopyPending()) copy() }

    override suspend fun copyNow(): Unit = rememberingFailure { if (canCopy && !isUntouched()) copy() }

    override suspend fun turnOffAndDeleteEveryCopy(): Unit = oneAtATime.withLock {
        memory.turnOff()
        val copies: List<DriveCopy> = drive.all()
        memory.forgetLastCopy()
        copies.forEach { copy: DriveCopy -> drive.delete(copy) }
    }

    private suspend fun hasChangedSinceLastCopy(): Boolean {
        val changedAt: Long = snapshots.latestLocalChangeAt() ?: return false
        val readAt: Instant? = memory.lastReadingThatCounts(clock.now())
        return readAt == null || changedAt >= readAt.toEpochMilliseconds()
    }

    private suspend fun rememberingFailure(work: suspend () -> Unit): Unit = oneAtATime.withLock {
        try {
            withContext(ioDispatcher) { work() }
        } catch (e: DomainException) {
            memory.recordFailure(e.asDriveCopyFailure())
            reportDefect("A copy to Drive failed", e)
            throw e
        } finally {
            copying.value = false
        }
    }

    private suspend fun copy() {
        copying.value = true
        val readAt: Instant = clock.now()
        val ledger: String = backups.exportToJson(readAt.toEpochMilliseconds(), appVersion)
        drive.save(DriveCopyName(memory.phoneCode, readAt).text, ledger.compressed())
        memory.recordCopy(readAt)
        try {
            cleanUp.deleteExpired(memory.phoneCode, readAt)
        } catch (e: DomainException) {
            reportDefect("The old copies in Drive could not be deleted", e)
        }
    }

    private fun reportDefect(message: String, failure: DomainException) {
        if (failure.isDefect) logger.warn(message, failure)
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

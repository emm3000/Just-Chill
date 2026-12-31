package com.emm.justchill.core.domain.shared.backup

import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class FindStoppedCopiesUseCase(
    private val availability: BackupAvailability,
    private val memory: DriveCopyMemory,
    private val copier: LedgerCopier,
    private val snapshots: SnapshotStore,
    private val isUntouched: CheckUntouchedLedgerUseCase,
    private val clock: Clock,
) {

    suspend operator fun invoke(): StoppedCopies? {
        if (!availability.isAvailable || !memory.isOn || copier.isCopying.value) return null
        val reason: StoppedCopies? = when (memory.lastFailure) {
            DriveCopyFailure.AccessLost -> StoppedCopies.AccessLost

            DriveCopyFailure.DriveFull -> StoppedCopies.DriveFull

            DriveCopyFailure.NoNetwork,
            DriveCopyFailure.Unknown,
            null,
            -> StoppedCopies.ChangesWaiting.takeIf { hasAChangeWaitedForMoreThanADay() }
        }
        return reason?.takeUnless { isUntouched() }
    }

    private suspend fun hasAChangeWaitedForMoreThanADay(): Boolean {
        val now: Instant = clock.now()
        val oldestChange: Instant = snapshots.oldestChangeNotCopied(memory.lastReadingThatCounts(now)) ?: return false
        return now - oldestChange > 1.days
    }
}

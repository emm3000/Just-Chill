package com.emm.justchill.core.domain.shared.backup

import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class RestoreSnapshotUseCase(
    private val previewRestore: PreviewRestoreUseCase,
    private val snapshotStore: SnapshotStore,
    private val driveCopyMemory: DriveCopyMemory,
) {

    suspend operator fun invoke(copy: DatedSnapshot, shown: PreviewedLedger, origin: CopyOrigin): RestoreOutcome {
        val stats: ImportStats = withContext(NonCancellable) { replaceLedger(copy, shown, origin) }
            ?: return RestoreOutcome.PhoneChanged(previewRestore(copy))
        return RestoreOutcome.Restored(stats)
    }

    private suspend fun replaceLedger(copy: DatedSnapshot, shown: PreviewedLedger, origin: CopyOrigin): ImportStats? {
        val stats: ImportStats = snapshotStore.restore(copy.content, replacing = shown.ledger) ?: return null
        driveCopyMemory.forgetLastCopy()
        if (origin == CopyOrigin.Drive) driveCopyMemory.turnOn()
        return stats
    }
}

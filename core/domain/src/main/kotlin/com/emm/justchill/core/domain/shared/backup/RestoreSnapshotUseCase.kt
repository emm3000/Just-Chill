package com.emm.justchill.core.domain.shared.backup

import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger

class RestoreSnapshotUseCase(
    private val remoteWriteMutex: RemoteWriteMutex,
    private val previewRestore: PreviewRestoreUseCase,
    private val snapshotStore: SnapshotStore,
) {

    suspend operator fun invoke(copy: DatedSnapshot, shown: PreviewedLedger): RestoreOutcome =
        remoteWriteMutex.withLock {
            val restored: RestoredLedger? = snapshotStore.restore(copy.content, replacing = shown.ledger)
            if (restored != null) return@withLock RestoreOutcome.Restored(restored.stats)
            RestoreOutcome.PhoneChanged(previewRestore(copy))
        }
}

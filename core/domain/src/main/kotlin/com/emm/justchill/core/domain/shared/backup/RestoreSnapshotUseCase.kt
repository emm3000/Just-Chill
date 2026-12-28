package com.emm.justchill.core.domain.shared.backup

import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.RestorePreview

class RestoreSnapshotUseCase(
    private val remoteWriteMutex: RemoteWriteMutex,
    private val previewRestore: PreviewRestoreUseCase,
    private val snapshotStore: SnapshotStore,
) {

    suspend operator fun invoke(copy: DatedSnapshot, shown: RestorePreview): RestoreOutcome =
        remoteWriteMutex.withLock {
            val phone: LocalSnapshot = snapshotStore.export()
            val current: RestorePreview = previewRestore(copy, phone)
            val restored: RestoredLedger? =
                if (current == shown) snapshotStore.restore(copy.content, replacing = phone) else null
            if (restored != null) return@withLock RestoreOutcome.Restored(restored.stats)
            RestoreOutcome.PhoneChanged(previewRestore(copy))
        }
}

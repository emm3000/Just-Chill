package com.emm.justchill.core.domain.shared.backup

import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger

class RestoreSnapshotUseCase(
    private val previewRestore: PreviewRestoreUseCase,
    private val snapshotStore: SnapshotStore,
) {

    suspend operator fun invoke(copy: DatedSnapshot, shown: PreviewedLedger): RestoreOutcome {
        val restored: RestoredLedger = snapshotStore.restore(copy.content, replacing = shown.ledger)
            ?: return RestoreOutcome.PhoneChanged(previewRestore(copy))
        return RestoreOutcome.Restored(restored.stats)
    }
}

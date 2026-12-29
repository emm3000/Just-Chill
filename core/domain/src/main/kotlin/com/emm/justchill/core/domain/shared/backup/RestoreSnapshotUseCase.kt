package com.emm.justchill.core.domain.shared.backup

import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class RestoreSnapshotUseCase(
    private val remoteWriteMutex: RemoteWriteMutex,
    private val previewRestore: PreviewRestoreUseCase,
    private val snapshotStore: SnapshotStore,
    private val ledgerReplacementListener: LedgerReplacementListener,
) {

    suspend operator fun invoke(copy: DatedSnapshot, shown: PreviewedLedger): RestoreOutcome =
        remoteWriteMutex.withLock {
            val restored: RestoredLedger? = replaceLedger(copy, shown)
            if (restored != null) return@withLock RestoreOutcome.Restored(restored.stats)
            RestoreOutcome.PhoneChanged(previewRestore(copy))
        }

    private suspend fun replaceLedger(copy: DatedSnapshot, shown: PreviewedLedger): RestoredLedger? =
        withContext(NonCancellable) {
            snapshotStore.restore(copy.content, replacing = shown.ledger)
                ?.also { ledgerReplacementListener.onLedgerReplaced() }
        }
}

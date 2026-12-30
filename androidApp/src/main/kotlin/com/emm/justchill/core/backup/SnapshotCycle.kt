package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.RemoteWriteMutex

internal class SnapshotCycle(
    private val refusals: SnapshotRefusals,
    private val ledgerUpload: LedgerUpload,
    private val retention: RetentionAfterUpload,
    private val remoteWriteMutex: RemoteWriteMutex,
) {

    suspend fun run(userId: String, manual: Boolean) {
        if (refusals.beforeTheLock(userId, manual) != null) return

        val outcome: SnapshotOutcome = remoteWriteMutex.withLock {
            refusals.underTheLock(userId, manual) ?: ledgerUpload.send(userId)
        }
        if (outcome == SnapshotOutcome.Recorded) retention.prune()
    }
}

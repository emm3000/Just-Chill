package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.RemoteWriteMutex

internal class SnapshotCycle(
    private val refusals: SnapshotRefusals,
    private val ledgerUpload: LedgerUpload,
    private val retention: RetentionAfterUpload,
    private val remoteWriteMutex: RemoteWriteMutex,
) {

    suspend fun run(userId: String, manual: Boolean): SnapshotOutcome {
        refusals.beforeTheLock(userId, manual)?.let { refusal: SnapshotOutcome -> return refusal }

        val outcome: SnapshotOutcome = remoteWriteMutex.withLock {
            refusals.underTheLock(userId, manual) ?: ledgerUpload.send(userId)
        }
        if (outcome is SnapshotOutcome.Recorded) retention.prune(userId, outcome.takenAt)
        return outcome
    }
}

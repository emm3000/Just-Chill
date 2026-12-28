package com.emm.justchill.core.domain.shared.backup.cloud

import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.settledUserId
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupMarkRecorder
import com.emm.justchill.core.domain.shared.backup.RestoreOutcome
import com.emm.justchill.core.domain.shared.backup.RestoredLedger
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class RestoreCloudSnapshotUseCase(
    private val remoteWriteMutex: RemoteWriteMutex,
    private val authRepository: AuthRepository,
    private val previewRestore: PreviewRestoreUseCase,
    private val snapshotStore: SnapshotStore,
    private val backupMarkRecorder: BackupMarkRecorder,
) {

    suspend operator fun invoke(snapshot: VerifiedCloudSnapshot, confirmed: PreviewedLedger): RestoreOutcome =
        remoteWriteMutex.withLock {
            refuseUnlessOwned(snapshot.source)
            val restored: RestoredLedger? = replaceLedger(snapshot, confirmed)
            if (restored != null) return@withLock RestoreOutcome.Restored(restored.stats)
            RestoreOutcome.PhoneChanged(previewRestore(snapshot.datedSnapshot))
        }

    private suspend fun refuseUnlessOwned(source: CloudSnapshot) {
        if (authRepository.settledUserId() != source.userId) {
            throw DomainException.Unauthorized("The snapshot belongs to an account that is not signed in")
        }
    }

    private suspend fun replaceLedger(snapshot: VerifiedCloudSnapshot, confirmed: PreviewedLedger): RestoredLedger? =
        withContext(NonCancellable) {
            val restored: RestoredLedger =
                snapshotStore.restore(snapshot.datedSnapshot.content, replacing = confirmed.ledger)
                    ?: return@withContext null
            val mark = BackupMark(
                snapshotTakenAt = snapshot.source.takenAt.toEpochMilliseconds(),
                recordedAt = restored.stampedAt,
                holdsWholeLedger = confirmed.preview.leftAlone.isNothing,
            )
            backupMarkRecorder.record(snapshot.source.userId, mark)
            restored
        }
}

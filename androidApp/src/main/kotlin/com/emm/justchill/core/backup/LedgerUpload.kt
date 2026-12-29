package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupUploader
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlin.time.Clock
import kotlin.time.Instant

internal class LedgerUpload(
    private val backupRepository: BackupRepository,
    private val metadata: BackupMetadataStore,
    private val uploader: BackupUploader,
    private val firstUploadWait: FirstUploadWait,
    private val anotherPhone: AnotherPhone,
    private val record: BackupRecord,
    private val account: SignedInAccount,
    private val appVersion: String,
    private val clock: Clock,
    private val logger: DiagnosticsLogger,
) {

    suspend fun send(userId: String): SnapshotOutcome {
        val isFailing: Boolean = metadata.failureState(userId).consecutiveFailures > 0
        val changeBefore: Long? = if (isFailing) backupRepository.latestLocalChangeAt() else null
        val takenAt: Instant = clock.now()
        val payload: String = backupRepository.exportToJson(
            exportedAt = takenAt.toEpochMilliseconds(),
            appVersion = appVersion,
        )
        val fileName: String = backupSnapshotName(takenAt)
        firstUploadWait.rememberNameWrittenHere(userId, fileName)
        anotherPhone.rememberUpload(userId, takenAt)
        uploader.upload(userId, fileName, payload)
        val holdsLastChange: Boolean = !isFailing || backupRepository.latestLocalChangeAt() == changeBefore
        if (account.userId != userId) {
            logger.warn(
                "backup upload finished for an account that is no longer signed in; the watermark " +
                    "is NOT recorded, the failure streak is left exactly as it was, and retention " +
                    "was skipped. Recording the watermark would mark that account backed up for the day " +
                    "on the strength of a snapshot this device can no longer see, and suppress the " +
                    "real one.",
            )
            return SnapshotOutcome.OwnerChanged
        }
        record.recordUpload(userId, takenAt, holdsLastChange)
        return SnapshotOutcome.Recorded(takenAt)
    }
}

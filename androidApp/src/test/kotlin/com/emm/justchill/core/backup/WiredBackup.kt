package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.auth.SessionBoundWork
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupMarkRecorder
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.backup.BackupRecordEraser
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupUploader
import com.emm.justchill.core.domain.shared.backup.LedgerReplacementListener
import com.emm.justchill.core.domain.shared.backup.cloud.CopyDecisionStore
import com.emm.justchill.core.domain.shared.backup.cloud.CopyOwnershipStore
import com.emm.justchill.core.domain.shared.backup.cloud.UndecidedCopies
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

internal class WiredBackup(val orchestrator: BackupOrchestrator, record: BackupRecord, owedRetries: OwedRetryStore) :
    BackupController by orchestrator,
    BackupMarkRecorder by record,
    BackupRecordEraser by record,
    LedgerReplacementListener by owedRetries {

    fun start(): Unit = orchestrator.start()
}

internal fun wiredBackup(
    backupRepository: BackupRepository,
    isLedgerUntouched: CheckUntouchedLedgerUseCase,
    uploader: BackupUploader,
    pruner: BackupPruner,
    undecidedCopies: UndecidedCopies,
    copyDecisions: CopyDecisionStore,
    copyOwnership: CopyOwnershipStore,
    metadata: BackupMetadataStore,
    remoteWriteMutex: RemoteWriteMutex,
    getSessionStatus: GetSessionStatusUseCase,
    sessionBoundWork: SessionBoundWork,
    appVersion: String,
    clock: Clock,
    timeZone: TimeZone,
    externalScope: CoroutineScope,
    backgroundEvents: Flow<Unit>,
    resumeEvents: Flow<Unit>,
    logger: DiagnosticsLogger,
    owedRetries: OwedRetryStore = OwedRetryStore(MapSettings()),
): WiredBackup {
    val account = SignedInAccount()
    val lock = BackupRecordLock()
    val published = PublishedHealth(metadata, copyDecisions, copyOwnership, account)
    val anotherPhone = AnotherPhone(copyOwnership, published, lock)
    val record = BackupRecord(
        metadata = metadata,
        copyDecisions = copyDecisions,
        copyOwnership = copyOwnership,
        owedRetries = owedRetries,
        published = published,
        anotherPhone = anotherPhone,
        lock = lock,
        clock = clock,
    )
    val firstUploadWait = FirstUploadWait(undecidedCopies, metadata, copyDecisions, published)
    val snapshotCycle = SnapshotCycle(
        refusals = SnapshotRefusals(
            metadata = metadata,
            record = record,
            backupRepository = backupRepository,
            isLedgerUntouched = isLedgerUntouched,
            firstUploadWait = firstUploadWait,
            clock = clock,
            timeZone = timeZone,
            logger = logger,
        ),
        ledgerUpload = LedgerUpload(
            backupRepository = backupRepository,
            metadata = metadata,
            uploader = uploader,
            firstUploadWait = firstUploadWait,
            anotherPhone = anotherPhone,
            record = record,
            account = account,
            appVersion = appVersion,
            clock = clock,
            logger = logger,
        ),
        retention = RetentionAfterUpload(pruner, anotherPhone, account, logger),
        remoteWriteMutex = remoteWriteMutex,
    )
    val orchestrator = BackupOrchestrator(
        snapshotCycle = snapshotCycle,
        record = record,
        published = published,
        account = account,
        changesAfterAFailure = ChangesAfterAFailure(backupRepository, record, logger),
        getSessionStatus = getSessionStatus,
        sessionBoundWork = sessionBoundWork,
        externalScope = externalScope,
        backgroundEvents = backgroundEvents,
        resumeEvents = resumeEvents,
        logger = logger,
    )
    return WiredBackup(orchestrator, record, owedRetries)
}

package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.auth.SessionBoundWork
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupMarkRecorder
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupPruneReport
import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.backup.BackupRecordEraser
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupUploader
import com.emm.justchill.core.domain.shared.backup.DeleteAnswer
import com.emm.justchill.core.domain.shared.backup.cloud.CopyDecisionStore
import com.emm.justchill.core.domain.shared.backup.cloud.CopyOwnershipStore
import com.emm.justchill.core.domain.shared.backup.cloud.UndecidedCopies
import com.emm.justchill.core.domain.shared.backup.hasLocalChangesSince
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.backup.toBackupFailureReason
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.concurrent.Volatile
import kotlin.time.Clock
import kotlin.time.Instant

class BackupOrchestrator(
    private val backupRepository: BackupRepository,
    private val isLedgerUntouched: CheckUntouchedLedgerUseCase,
    private val uploader: BackupUploader,
    private val pruner: BackupPruner,
    undecidedCopies: UndecidedCopies,
    private val copyDecisions: CopyDecisionStore,
    copyOwnership: CopyOwnershipStore,
    private val metadata: BackupMetadataStore,
    private val remoteWriteMutex: RemoteWriteMutex,
    private val getSessionStatus: GetSessionStatusUseCase,
    private val sessionBoundWork: SessionBoundWork,
    private val appVersion: String,
    private val clock: Clock,
    private val timeZone: TimeZone,
    private val externalScope: CoroutineScope,
    private val backgroundEvents: Flow<Unit>,
    private val resumeEvents: Flow<Unit>,
    private val logger: DiagnosticsLogger,
) : BackupController,
    BackupMarkRecorder,
    BackupRecordEraser {

    private val _isBackingUp: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isBackingUp: StateFlow<Boolean> = _isBackingUp.asStateFlow()

    private val _events: MutableSharedFlow<BackupEvent> = MutableSharedFlow(replay = 0, extraBufferCapacity = 1)
    override val events: Flow<BackupEvent> = _events.asSharedFlow()

    private val published =
        PublishedHealth(metadata, copyDecisions, copyOwnership, signedInUserId = { currentUserId })
    override val health: StateFlow<BackupHealth> = published.health

    private val firstUploadWait = FirstUploadWait(undecidedCopies, copyDecisions, published)

    private val recordLock = Any()

    private val anotherPhone = AnotherPhone(copyOwnership, published, recordLock)

    private val record = BackupRecord(metadata, copyDecisions, copyOwnership, published, recordLock)

    private val requestChannel: Channel<Int> = Channel(Channel.CONFLATED)

    @Volatile
    private var currentUserId: String? = null

    @Volatile
    private var manualRequestSession: Int? = null

    @Volatile
    private var started: Boolean = false

    override fun requestBackup(manual: Boolean) {
        if (!started) {
            logger.warn(
                "backup requested (manual=$manual) before the orchestrator started; the request is " +
                    "being dropped rather than queued onto a channel nothing drains",
            )
            return
        }
        val session: Int = sessionBoundWork.sessionNumber
        if (manual) manualRequestSession = session
        requestChannel.trySend(session)
    }

    override fun keepThisPhone(newestCopySeen: Instant) {
        val userId: String = currentUserId ?: return
        copyDecisions.keepThisPhone(userId)
        anotherPhone.settleUntil(userId, newestCopySeen)
    }

    override fun acknowledgeDestination(requestCycle: Boolean) {
        val userId: String = currentUserId ?: return
        metadata.setDestinationDisclosed(userId, clock.now().toEpochMilliseconds())
        published.publish(userId)
        if (requestCycle) requestBackup(manual = true)
    }

    fun start() {
        started = true

        externalScope.launch {
            for (session in requestChannel) {
                sessionBoundWork.runWithin(session) { runBackup(session) }
            }
        }

        externalScope.launchResilientTrigger("lifecycle", logger) {
            getSessionStatus().settledUserId().flatMapLatest { userId ->
                currentUserId = userId
                if (userId == null) {
                    published.withdraw()
                    emptyFlow()
                } else {
                    published.publish(userId)
                    merge(backgroundEvents, resumeEvents)
                }
            }.collect { requestBackup() }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun runBackup(session: Int) {
        val manual: Boolean = manualRequestSession == session
        manualRequestSession = null
        _isBackingUp.value = true
        val userId: String? = currentUserId
        try {
            if (userId == null) {
                if (manual) _events.tryEmit(BackupEvent.Failed(DomainException.Unauthorized(NO_SESSION)))
                return
            }
            val event: BackupEvent? = takeSnapshot(userId, manual).toEventOrNull()
            if (manual && event != null) _events.tryEmit(event)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            val kind: String = if (manual) "manual" else "auto"
            val failure: DomainException = e.asDomainException()
            val reason: BackupFailureReason = failure.toBackupFailureReason()
            val state: BackupFailureState? = userId?.let { record.recordFailureUnlessForgotten(it, reason) }
            if (state == null) {
                logger.warn("backup cycle failed ($kind) for an account already forgotten: reason=$reason", e)
                return
            }
            if (manual) _events.tryEmit(BackupEvent.Failed(failure))
            logger.warn(
                "backup cycle failed ($kind): reason=$reason, consecutive failures=${state.consecutiveFailures}, " +
                    "${e::class.simpleName}. " +
                    "The last-successful watermark is untouched, so the next trigger retries.",
                e,
            )
        } finally {
            _isBackingUp.value = false
        }
    }

    private suspend fun takeSnapshot(userId: String, manual: Boolean): SnapshotOutcome {
        refusalOf(userId, manual)?.let { refusal: SnapshotOutcome -> return refusal }

        val outcome: SnapshotOutcome = remoteWriteMutex.withLock {
            refusalOf(userId, manual) ?: when {
                isLedgerUntouched() -> SnapshotOutcome.LedgerUntouched
                firstUploadWait.isNeededFor(userId) -> SnapshotOutcome.CopiesUndecided
                else -> uploadLedger(userId)
            }
        }
        if (outcome is SnapshotOutcome.Recorded) {
            val found: List<Instant>? = pruner.pruneOrWarn(logger)
            if (found != null && currentUserId == userId) anotherPhone.lookIn(found, userId, outcome.takenAt)
        }
        return outcome
    }

    private suspend fun refusalOf(userId: String, manual: Boolean): SnapshotOutcome? = when {
        metadata.destinationDisclosedAt(userId) == null -> {
            logger.warn(
                "backup cycle refused: this device has not disclosed to this account that its whole " +
                    "ledger, including rows written under a previous account, goes into this " +
                    "account's backup. Nothing is exported or uploaded until Perfil is acknowledged.",
            )
            SnapshotOutcome.DestinationUndisclosed
        }

        !manual && !backupRepository.isDue(record.markUnlessDeleted(userId), clock.now(), timeZone) ->
            SnapshotOutcome.NotDue

        else -> null
    }

    private suspend fun uploadLedger(userId: String): SnapshotOutcome {
        val takenAt: Instant = clock.now()
        val payload: String = backupRepository.exportToJson(
            exportedAt = takenAt.toEpochMilliseconds(),
            appVersion = appVersion,
        )
        val fileName: String = backupSnapshotName(takenAt)
        if (metadata.mark(userId) == null && !copyDecisions.hasKeptThisPhone(userId)) {
            copyDecisions.rememberNameWrittenHere(userId, fileName)
        }
        anotherPhone.rememberUpload(userId, takenAt)
        uploader.upload(userId, fileName, payload)
        if (currentUserId != userId) {
            logger.warn(
                "backup upload finished for an account that is no longer signed in; the watermark " +
                    "is NOT recorded, the failure streak is left exactly as it was, and retention " +
                    "was skipped. Recording the watermark would mark that account backed up for the day " +
                    "on the strength of a snapshot this device can no longer see, and suppress the " +
                    "real one.",
            )
            return SnapshotOutcome.OwnerChanged
        }
        metadata.clearFailures(userId)
        record.setMark(userId, BackupMark.uploadedAt(takenAt.toEpochMilliseconds()))
        return SnapshotOutcome.Recorded(takenAt)
    }

    override fun record(userId: String, mark: BackupMark) {
        record.setMark(userId, mark)
        anotherPhone.settleUntil(
            userId,
            Instant.fromEpochMilliseconds(maxOf(mark.recordedAt, mark.snapshotTakenAt)),
        )
    }

    override fun forget(userId: String): Unit = record.forget(userId)

    override suspend fun forgetMarkUnlessRefused(
        userId: String,
        deleteCopy: suspend () -> DeleteAnswer,
    ): DeleteAnswer = record.forgetMarkUnlessRefused(userId, deleteCopy)

    private companion object {
        const val NO_SESSION: String = "Snapshot backup requested with no session; the request was discarded"
    }
}

private sealed interface SnapshotOutcome {
    data class Recorded(val takenAt: Instant) : SnapshotOutcome
    data object NotDue : SnapshotOutcome
    data object OwnerChanged : SnapshotOutcome
    data object DestinationUndisclosed : SnapshotOutcome
    data object LedgerUntouched : SnapshotOutcome
    data object CopiesUndecided : SnapshotOutcome
}

private const val OWNER_CHANGED: String = "Snapshot backup finished for an account that is no longer signed in"

private fun SnapshotOutcome.toEventOrNull(): BackupEvent? = when (this) {
    is SnapshotOutcome.Recorded -> BackupEvent.Succeeded

    SnapshotOutcome.OwnerChanged -> BackupEvent.Failed(DomainException.Unauthorized(OWNER_CHANGED))

    SnapshotOutcome.NotDue,
    SnapshotOutcome.DestinationUndisclosed,
    SnapshotOutcome.LedgerUntouched,
    SnapshotOutcome.CopiesUndecided,
    -> null
}

private fun Flow<SessionStatus>.settledUserId(): Flow<String?> = this
    .filter { status -> status !is SessionStatus.Initializing }
    .map { status -> (status as? SessionStatus.Authenticated)?.user?.userId }
    .distinctUntilChanged()

private fun Exception.asDomainException(): DomainException = this as? DomainException ?: DomainException.Unknown(this)

private suspend fun BackupRepository.isDue(mark: BackupMark?, now: Instant, timeZone: TimeZone): Boolean =
    hasLocalChangesSince(latestLocalChangeAt(), mark) &&
        !alreadyBackedUpOn(mark?.recordedAt, now, timeZone)

private fun alreadyBackedUpOn(recordedAt: Long?, now: Instant, timeZone: TimeZone): Boolean =
    recordedAt != null && timeZone.dayOf(Instant.fromEpochMilliseconds(recordedAt)) == timeZone.dayOf(now)

private fun TimeZone.dayOf(instant: Instant): LocalDate = instant.toLocalDateTime(this).date

@Suppress("TooGenericExceptionCaught")
private suspend fun BackupPruner.pruneOrWarn(logger: DiagnosticsLogger): List<Instant>? {
    try {
        val report: BackupPruneReport = prune()
        val failed: List<String> = report.failedDeletes
        if (failed.isNotEmpty()) {
            logger.warn("backup prune could not delete ${failed.size} object(s)")
        }
        return report.foundTakenAt
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logger.warn(
            "backup prune failed after a verified upload: ${e::class.simpleName}. " +
                "The snapshot is stored and recorded; only retention was skipped.",
            e,
        )
        return null
    }
}

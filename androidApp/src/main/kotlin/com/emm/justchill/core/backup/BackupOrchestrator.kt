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
import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupUploader
import com.emm.justchill.core.domain.shared.backup.hasLocalChangesSince
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.backup.toBackupFailureReason
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.concurrent.Volatile
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Suppress("LongParameterList")
class BackupOrchestrator(
    private val backupRepository: BackupRepository,
    private val isLedgerUntouched: CheckUntouchedLedgerUseCase,
    private val uploader: BackupUploader,
    private val pruner: BackupPruner,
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
    BackupMarkRecorder {

    private val _isBackingUp: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isBackingUp: StateFlow<Boolean> = _isBackingUp.asStateFlow()

    private val _events: MutableSharedFlow<BackupEvent> = MutableSharedFlow(replay = 0, extraBufferCapacity = 1)
    override val events: Flow<BackupEvent> = _events.asSharedFlow()

    private val _health: MutableStateFlow<BackupHealth> = MutableStateFlow(BackupHealth.None)
    override val health: StateFlow<BackupHealth> = _health.asStateFlow()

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

    override fun acknowledgeDestination(requestCycle: Boolean) {
        val userId: String = currentUserId ?: return
        metadata.setDestinationDisclosed(userId, clock.now().toEpochMilliseconds())
        publishHealth(userId, metadata.failureState(userId))
        if (requestCycle) requestBackup(manual = true)
    }

    fun start() {
        started = true

        externalScope.launch {
            for (session in requestChannel) {
                sessionBoundWork.runWithin(session) { runBackup(session) }
            }
        }

        launchResilientTrigger("lifecycle") {
            getSessionStatus().settledUserId().flatMapLatest { userId ->
                currentUserId = userId
                if (userId == null) {
                    _health.value = BackupHealth.None
                    emptyFlow()
                } else {
                    publishHealth(userId, metadata.failureState(userId))
                    merge(backgroundEvents, resumeEvents)
                }
            }.collect { requestBackup() }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun launchResilientTrigger(name: String, block: suspend () -> Unit) {
        externalScope.launch {
            while (isActive) {
                try {
                    block()
                    logger.warn("backup trigger '$name' completed unexpectedly; not restarting")
                    return@launch
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logger.warn("backup trigger '$name' failed; restarting in $TRIGGER_RETRY_DELAY", e)
                    delay(TRIGGER_RETRY_DELAY)
                }
            }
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
            if (manual) _events.tryEmit(BackupEvent.Failed(failure))
            val streak: Int = if (userId == null) 0 else recordFailure(userId, reason)
            logger.warn(
                "backup cycle failed ($kind): reason=$reason, consecutive failures=$streak, " +
                    "${e::class.simpleName}. " +
                    "The last-successful watermark is untouched, so the next trigger retries.",
                e,
            )
        } finally {
            _isBackingUp.value = false
        }
    }

    private fun recordFailure(userId: String, reason: BackupFailureReason): Int {
        val state: BackupFailureState = metadata.recordFailure(userId, reason)
        publishHealth(userId, state)
        return state.consecutiveFailures
    }

    private fun publishHealth(userId: String, state: BackupFailureState) {
        if (currentUserId != userId) return
        val published = BackupHealth(
            mark = metadata.mark(userId),
            consecutiveFailures = state.consecutiveFailures,
            lastFailureReason = state.lastReason,
            canUploadToDestination = metadata.destinationDisclosedAt(userId) != null,
        )
        _health.value = published
        if (currentUserId != userId) _health.withdrawUnlessReplaced(published)
    }

    private suspend fun takeSnapshot(userId: String, manual: Boolean): SnapshotOutcome {
        val refusal: SnapshotOutcome? = when {
            metadata.destinationDisclosedAt(userId) == null -> {
                logger.warn(
                    "backup cycle refused: this device has not disclosed to $userId that its whole " +
                        "ledger, including rows written under a previous account, goes into this " +
                        "account's backup. Nothing is exported or uploaded until Perfil is acknowledged.",
                )
                SnapshotOutcome.DestinationUndisclosed
            }

            !manual && !backupRepository.isDue(metadata.mark(userId), clock.now(), timeZone) -> SnapshotOutcome.NotDue

            else -> null
        }
        if (refusal != null) return refusal

        val outcome: SnapshotOutcome = remoteWriteMutex.withLock {
            when {
                !manual && !backupRepository.isDue(metadata.mark(userId), clock.now(), timeZone) ->
                    SnapshotOutcome.NotDue

                isLedgerUntouched() -> SnapshotOutcome.LedgerUntouched

                else -> uploadLedger(userId)
            }
        }
        if (outcome == SnapshotOutcome.Recorded) prune()
        return outcome
    }

    private suspend fun uploadLedger(userId: String): SnapshotOutcome {
        val takenAt: Instant = clock.now()
        val payload: String = backupRepository.exportToJson(
            exportedAt = takenAt.toEpochMilliseconds(),
            appVersion = appVersion,
        )
        uploader.upload(userId, backupSnapshotName(takenAt), payload)
        if (currentUserId != userId) {
            logger.warn(
                "backup upload finished for an account that is no longer signed in; the watermark " +
                    "is NOT recorded, the failure streak is left exactly as it was, and retention " +
                    "was skipped. Recording the watermark would mark $userId backed up for the day " +
                    "on the strength of a snapshot this device can no longer see, and suppress the " +
                    "real one.",
            )
            return SnapshotOutcome.OwnerChanged
        }
        metadata.clearFailures(userId)
        record(userId, BackupMark.uploadedAt(takenAt.toEpochMilliseconds()))
        return SnapshotOutcome.Recorded
    }

    override fun record(userId: String, mark: BackupMark) {
        metadata.setMark(userId, mark)
        publishHealth(userId, metadata.failureState(userId))
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun prune() {
        try {
            val failed: List<String> = pruner.prune().failedDeletes
            if (failed.isNotEmpty()) {
                logger.warn("backup prune could not delete ${failed.size} object(s): $failed")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn(
                "backup prune failed after a verified upload: ${e::class.simpleName}. " +
                    "The snapshot is stored and recorded; only retention was skipped.",
                e,
            )
        }
    }

    private companion object {
        val TRIGGER_RETRY_DELAY: Duration = 5.seconds
        const val NO_SESSION: String = "Snapshot backup requested with no session; the request was discarded"
    }
}

private enum class SnapshotOutcome { Recorded, NotDue, OwnerChanged, DestinationUndisclosed, LedgerUntouched }

private const val OWNER_CHANGED: String = "Snapshot backup finished for an account that is no longer signed in"

private fun SnapshotOutcome.toEventOrNull(): BackupEvent? = when (this) {
    SnapshotOutcome.Recorded -> BackupEvent.Succeeded

    SnapshotOutcome.OwnerChanged -> BackupEvent.Failed(DomainException.Unauthorized(OWNER_CHANGED))

    SnapshotOutcome.NotDue,
    SnapshotOutcome.DestinationUndisclosed,
    SnapshotOutcome.LedgerUntouched,
    -> null
}

private fun Flow<SessionStatus>.settledUserId(): Flow<String?> = this
    .filter { status -> status !is SessionStatus.Initializing }
    .map { status -> (status as? SessionStatus.Authenticated)?.user?.userId }
    .distinctUntilChanged()

private fun MutableStateFlow<BackupHealth>.withdrawUnlessReplaced(published: BackupHealth) {
    compareAndSet(published, BackupHealth.None)
}

private fun Exception.asDomainException(): DomainException = this as? DomainException ?: DomainException.Unknown(this)

private suspend fun BackupRepository.isDue(mark: BackupMark?, now: Instant, timeZone: TimeZone): Boolean =
    hasLocalChangesSince(latestLocalChangeAt(), mark) &&
        !alreadyBackedUpOn(mark?.recordedAt, now, timeZone)

private fun alreadyBackedUpOn(recordedAt: Long?, now: Instant, timeZone: TimeZone): Boolean =
    recordedAt != null && timeZone.dayOf(Instant.fromEpochMilliseconds(recordedAt)) == timeZone.dayOf(now)

private fun TimeZone.dayOf(instant: Instant): LocalDate = instant.toLocalDateTime(this).date

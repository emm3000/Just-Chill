package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.auth.SessionEnds
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupUploader
import com.emm.justchill.core.domain.shared.backup.hasLocalChangesSince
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
    private val uploader: BackupUploader,
    private val pruner: BackupPruner,
    private val metadata: BackupMetadataStore,
    private val remoteWriteMutex: RemoteWriteMutex,
    private val getSessionStatus: GetSessionStatusUseCase,
    private val sessionEnds: SessionEnds,
    private val appVersion: String,
    private val clock: Clock,
    private val timeZone: TimeZone,
    private val externalScope: CoroutineScope,
    private val backgroundEvents: Flow<Unit>,
    private val resumeEvents: Flow<Unit>,
    private val logger: DiagnosticsLogger,
) : BackupController {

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
    private var endsBeforeManualRequest: Int? = null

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
        val endsBefore: Int = sessionEnds.endsSoFar
        if (manual) endsBeforeManualRequest = endsBefore
        requestChannel.trySend(endsBefore)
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
            for (endsBefore in requestChannel) {
                sessionEnds.runUnlessEndedSince(endsBefore) { runBackup(endsBefore) }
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
    private suspend fun runBackup(endsBefore: Int) {
        val manual: Boolean = endsBeforeManualRequest == endsBefore
        endsBeforeManualRequest = null
        _isBackingUp.value = true
        val userId: String? = currentUserId
        try {
            if (userId == null) {
                if (manual) _events.tryEmit(BackupEvent.Failed(DomainException.Unauthorized(NO_SESSION)))
                return
            }
            report(manual, takeSnapshot(userId, manual))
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

    private fun report(manual: Boolean, outcome: SnapshotOutcome) {
        if (!manual) return
        val event: BackupEvent? = when (outcome) {
            SnapshotOutcome.Recorded -> BackupEvent.Succeeded

            SnapshotOutcome.OwnerChanged -> BackupEvent.Failed(DomainException.Unauthorized(OWNER_CHANGED))

            SnapshotOutcome.NotDue,
            SnapshotOutcome.DestinationUndisclosed,
            -> null
        }
        if (event != null) _events.tryEmit(event)
    }

    private fun recordFailure(userId: String, reason: BackupFailureReason): Int {
        val state: BackupFailureState = metadata.recordFailure(userId, reason)
        publishHealth(userId, state)
        return state.consecutiveFailures
    }

    private fun publishHealth(userId: String, state: BackupFailureState) {
        if (currentUserId != userId) return
        val published = BackupHealth(
            lastSuccessfulBackupAt = metadata.lastSuccessfulBackupAt(userId),
            consecutiveFailures = state.consecutiveFailures,
            lastFailureReason = state.lastReason,
            canUploadToDestination = metadata.destinationDisclosedAt(userId) != null,
        )
        _health.value = published
        if (currentUserId != userId) _health.withdrawUnlessReplaced(published)
    }

    private suspend fun takeSnapshot(userId: String, manual: Boolean): SnapshotOutcome {
        val takenAt: Instant = clock.now()
        val refusal: SnapshotOutcome? = when {
            metadata.destinationDisclosedAt(userId) == null -> {
                logger.warn(
                    "backup cycle refused: this device has not disclosed to $userId that its whole " +
                        "ledger, including rows written under a previous account, goes into this " +
                        "account's backup. Nothing is exported or uploaded until Perfil is acknowledged.",
                )
                SnapshotOutcome.DestinationUndisclosed
            }

            !manual && !isBackupDue(userId, takenAt) -> SnapshotOutcome.NotDue

            else -> null
        }
        if (refusal != null) return refusal

        val payload: String = backupRepository.exportToJson(
            exportedAt = takenAt.toEpochMilliseconds(),
            appVersion = appVersion,
        )
        val stillTheSameAccount: Boolean = remoteWriteMutex.withLock {
            uploader.upload(userId, backupSnapshotName(takenAt), payload)
            val sameAccount: Boolean = currentUserId == userId
            if (sameAccount) {
                metadata.setLastSuccessfulBackupAt(userId, takenAt.toEpochMilliseconds())
                metadata.clearFailures(userId)
                publishHealth(userId, BackupFailureState.None)
            }
            sameAccount
        }
        if (stillTheSameAccount) {
            prune()
        } else {
            logger.warn(
                "backup upload finished for an account that is no longer signed in; the watermark " +
                    "is NOT recorded, the failure streak is left exactly as it was, and retention " +
                    "was skipped. Recording the watermark would mark $userId backed up for the day " +
                    "on the strength of a snapshot this device can no longer see, and suppress the " +
                    "real one.",
            )
        }
        return if (stillTheSameAccount) SnapshotOutcome.Recorded else SnapshotOutcome.OwnerChanged
    }

    private suspend fun isBackupDue(userId: String, now: Instant): Boolean {
        val lastSuccessAt: Long? = metadata.lastSuccessfulBackupAt(userId)
        return hasLocalChangesSince(backupRepository.latestLocalChangeAt(), lastSuccessAt) &&
            !alreadyBackedUpOn(lastSuccessAt, now, timeZone)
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
        const val OWNER_CHANGED: String = "Snapshot backup finished for an account that is no longer signed in"
        const val NO_SESSION: String = "Snapshot backup requested with no session; the request was discarded"
    }
}

private enum class SnapshotOutcome { Recorded, NotDue, OwnerChanged, DestinationUndisclosed }

private fun Flow<SessionStatus>.settledUserId(): Flow<String?> = this
    .filter { status -> status !is SessionStatus.Initializing }
    .map { status -> (status as? SessionStatus.Authenticated)?.user?.userId }
    .distinctUntilChanged()

private fun MutableStateFlow<BackupHealth>.withdrawUnlessReplaced(published: BackupHealth) {
    compareAndSet(published, BackupHealth.None)
}

private fun Exception.asDomainException(): DomainException = this as? DomainException ?: DomainException.Unknown(this)

private fun alreadyBackedUpOn(lastSuccessAt: Long?, now: Instant, timeZone: TimeZone): Boolean =
    lastSuccessAt != null && timeZone.dayOf(Instant.fromEpochMilliseconds(lastSuccessAt)) == timeZone.dayOf(now)

private fun TimeZone.dayOf(instant: Instant): LocalDate = instant.toLocalDateTime(this).date

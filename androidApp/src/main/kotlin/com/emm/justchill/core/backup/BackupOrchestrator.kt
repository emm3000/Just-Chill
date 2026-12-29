package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.auth.SessionBoundWork
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupHealth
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
import kotlin.concurrent.Volatile
import kotlin.time.Instant

class BackupOrchestrator internal constructor(
    private val snapshotCycle: SnapshotCycle,
    private val record: BackupRecord,
    private val published: PublishedHealth,
    private val account: SignedInAccount,
    private val changesAfterAFailure: ChangesAfterAFailure,
    private val getSessionStatus: GetSessionStatusUseCase,
    private val sessionBoundWork: SessionBoundWork,
    private val externalScope: CoroutineScope,
    private val backgroundEvents: Flow<Unit>,
    private val resumeEvents: Flow<Unit>,
    private val logger: DiagnosticsLogger,
) : BackupController {

    private val _isBackingUp: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isBackingUp: StateFlow<Boolean> = _isBackingUp.asStateFlow()

    private val _events: MutableSharedFlow<BackupEvent> = MutableSharedFlow(replay = 0, extraBufferCapacity = 1)
    override val events: Flow<BackupEvent> = _events.asSharedFlow()

    override val health: StateFlow<BackupHealth> = published.health

    private val requestChannel: Channel<Int> = Channel(Channel.CONFLATED)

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
        val userId: String = account.userId ?: return
        record.keepThisPhone(userId, newestCopySeen)
    }

    override fun acknowledgeDestination(requestCycle: Boolean) {
        val userId: String = account.userId ?: return
        record.acknowledgeDestination(userId)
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
                account.userId = userId
                if (userId == null) {
                    published.withdraw()
                    emptyFlow()
                } else {
                    published.publish(userId)
                    merge(backgroundEvents, resumeEvents, changesAfterAFailure(userId))
                }
            }.collect { requestBackup() }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun runBackup(session: Int) {
        val manual: Boolean = manualRequestSession == session
        manualRequestSession = null
        _isBackingUp.value = true
        val userId: String? = account.userId
        try {
            if (userId == null) {
                if (manual) _events.tryEmit(BackupEvent.Failed(DomainException.Unauthorized(NO_SESSION)))
                return
            }
            val event: BackupEvent? = snapshotCycle.run(userId, manual).toEventOrNull()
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
                    "The last-successful watermark is untouched, so a later trigger retries.",
                e,
            )
        } finally {
            _isBackingUp.value = false
        }
    }

    private companion object {
        const val NO_SESSION: String = "Snapshot backup requested with no session; the request was discarded"
    }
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

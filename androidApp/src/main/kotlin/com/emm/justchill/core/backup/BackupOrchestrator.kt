package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.auth.SessionBoundWork
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.backup.BackupController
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlin.concurrent.Volatile

class BackupOrchestrator internal constructor(
    private val snapshotCycle: SnapshotCycle,
    private val record: BackupRecord,
    private val published: PublishedHealth,
    private val account: SignedInAccount,
    private val getSessionStatus: GetSessionStatusUseCase,
    private val sessionBoundWork: SessionBoundWork,
    private val externalScope: CoroutineScope,
    private val backgroundEvents: Flow<Unit>,
    private val resumeEvents: Flow<Unit>,
    private val logger: DiagnosticsLogger,
) : BackupController {

    private val _isBackingUp: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isBackingUp: StateFlow<Boolean> = _isBackingUp.asStateFlow()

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

    override fun keepThisPhone() {
        val userId: String = account.userId ?: return
        record.keepThisPhone(userId)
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
                    merge(backgroundEvents, resumeEvents)
                }
            }.collect { requestBackup() }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun runBackup(session: Int) {
        val manual: Boolean = manualRequestSession == session
        manualRequestSession = null
        val userId: String = account.userId ?: return
        _isBackingUp.value = true
        try {
            snapshotCycle.run(userId, manual)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            val kind: String = if (manual) "manual" else "auto"
            val reason: BackupFailureReason = e.asDomainException().toBackupFailureReason()
            val state: BackupFailureState? = record.recordFailureUnlessForgotten(userId, reason)
            if (state == null) {
                logger.warn("backup cycle failed ($kind) for an account already forgotten: reason=$reason", e)
                return
            }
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
}

private fun Flow<SessionStatus>.settledUserId(): Flow<String?> = this
    .filter { status -> status !is SessionStatus.Initializing }
    .map { status -> (status as? SessionStatus.Authenticated)?.user?.userId }
    .distinctUntilChanged()

private fun Exception.asDomainException(): DomainException = this as? DomainException ?: DomainException.Unknown(this)

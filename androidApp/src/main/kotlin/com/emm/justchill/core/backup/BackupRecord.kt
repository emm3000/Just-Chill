package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupMarkRecorder
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupRecordEraser
import com.emm.justchill.core.domain.shared.backup.DeleteAnswer
import com.emm.justchill.core.domain.shared.backup.cloud.CopyDecisionStore
import com.emm.justchill.core.domain.shared.backup.cloud.CopyOwnershipStore
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.time.Clock
import kotlin.time.Instant

internal class BackupRecord(
    private val metadata: BackupMetadataStore,
    private val copyDecisions: CopyDecisionStore,
    private val copyOwnership: CopyOwnershipStore,
    private val owedRetries: OwedRetryStore,
    private val published: PublishedHealth,
    private val anotherPhone: AnotherPhone,
    private val lock: BackupRecordLock,
    private val clock: Clock,
) : BackupMarkRecorder,
    BackupRecordEraser {

    private var markAwaitingItsDelete: Pair<String, BackupMark>? = null

    fun acknowledgeDestination(userId: String) {
        metadata.setDestinationDisclosed(userId, clock.now().toEpochMilliseconds())
        published.publish(userId)
    }

    fun keepThisPhone(userId: String, newestCopySeen: Instant) {
        copyDecisions.keepThisPhone(userId)
        anotherPhone.settleUntil(userId, newestCopySeen)
    }

    fun recordUpload(userId: String, takenAt: Instant, holdsLastChange: Boolean) {
        if (holdsLastChange) {
            owedRetries.clear(userId)
            metadata.clearFailures(userId)
        } else {
            owedRetries.owe(userId, OwedRetry(notBefore = clock.now(), refusals = 0))
        }
        setMark(userId, BackupMark.uploadedAt(takenAt.toEpochMilliseconds()))
    }

    override fun record(userId: String, mark: BackupMark) {
        owedRetries.onLedgerReplaced()
        setMark(userId, mark)
        anotherPhone.settleUntil(
            userId,
            Instant.fromEpochMilliseconds(maxOf(mark.recordedAt, mark.snapshotTakenAt)),
        )
    }

    private fun setMark(userId: String, mark: BackupMark) {
        metadata.setMark(userId, mark)
        published.publish(userId)
    }

    fun markUnlessDeleted(userId: String): BackupMark? = synchronized(lock) {
        metadata.mark(userId) ?: markAwaitingItsDelete?.takeIf { [owner: String] -> owner == userId }?.second
    }

    fun recordFailureUnlessForgotten(userId: String, reason: BackupFailureReason): BackupFailureState? =
        synchronized(lock) {
            if (metadata.destinationDisclosedAt(userId) == null) return null
            val state: BackupFailureState = metadata.recordFailure(userId, reason)
            owedRetries.owe(userId, owedRetries.retry(userId).afterAFailure(reason, clock.now()))
            published.publish(userId, state)
            state
        }

    fun owedRetryUnlessDeleting(userId: String): OwedRetry? = synchronized(lock) {
        val isDeleteInFlight: Boolean = markAwaitingItsDelete?.first == userId
        if (isDeleteInFlight) null else owedRetries.retry(userId)
    }

    override fun forget(userId: String) {
        synchronized(lock) {
            metadata.clear(userId)
            copyDecisions.clear(userId)
            copyOwnership.clear(userId)
            owedRetries.clear(userId)
            published.publish(userId)
        }
    }

    override suspend fun forgetMarkUnlessRefused(
        userId: String,
        deleteCopy: suspend () -> DeleteAnswer,
    ): DeleteAnswer {
        currentCoroutineContext().ensureActive()
        val mark: BackupMark = metadata.mark(userId) ?: return deleteCopy()
        copyDecisions.keepThisPhone(userId)
        synchronized(lock) {
            markAwaitingItsDelete = userId to mark
            metadata.clearMark(userId)
        }
        var answer: DeleteAnswer = DeleteAnswer.NeverCame
        try {
            answer = deleteCopy()
            return answer
        } finally {
            settle(userId, mark, answer)
        }
    }

    private fun settle(userId: String, mark: BackupMark, answer: DeleteAnswer) {
        synchronized(lock) {
            if (answer == DeleteAnswer.Refused) metadata.setMark(userId, mark)
            markAwaitingItsDelete = null
            published.publish(userId)
        }
    }
}

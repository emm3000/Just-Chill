package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupRecordEraser
import com.emm.justchill.core.domain.shared.backup.DeleteAnswer
import com.emm.justchill.core.domain.shared.backup.cloud.CopyDecisionStore
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class BackupRecord(
    private val metadata: BackupMetadataStore,
    private val copyDecisions: CopyDecisionStore,
    private val published: PublishedHealth,
) : BackupRecordEraser {

    private val lock = Any()

    fun recordFailureUnlessForgotten(userId: String, reason: BackupFailureReason): BackupFailureState? =
        synchronized(lock) {
            if (metadata.destinationDisclosedAt(userId) == null) return null
            metadata.recordFailure(userId, reason).also { state -> published.publish(userId, state) }
        }

    override fun forget(userId: String) {
        synchronized(lock) {
            metadata.clear(userId)
            copyDecisions.clear(userId)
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
        metadata.clearMark(userId)
        try {
            val answer: DeleteAnswer = deleteCopy()
            if (answer == DeleteAnswer.Refused) metadata.setMark(userId, mark)
            return answer
        } finally {
            synchronized(lock) { published.publish(userId) }
        }
    }
}

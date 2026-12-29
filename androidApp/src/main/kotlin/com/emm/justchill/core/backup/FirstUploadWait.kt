package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupMarkReader
import com.emm.justchill.core.domain.shared.backup.cloud.CopyDecisionStore
import com.emm.justchill.core.domain.shared.backup.cloud.UndecidedCopies

internal class FirstUploadWait(
    private val undecidedCopies: UndecidedCopies,
    private val markReader: BackupMarkReader,
    private val copyDecisions: CopyDecisionStore,
    private val published: PublishedHealth,
) {

    suspend fun isNeededFor(userId: String): Boolean {
        val isNeeded: Boolean = undecidedCopies.isAnyFor(userId)
        copyDecisions.setAwaitingDecision(userId, isNeeded)
        published.publish(userId)
        return isNeeded
    }

    fun rememberNameWrittenHere(userId: String, fileName: String) {
        if (markReader.mark(userId) == null && !copyDecisions.hasKeptThisPhone(userId)) {
            copyDecisions.rememberNameWrittenHere(userId, fileName)
        }
    }
}

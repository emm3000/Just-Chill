package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.cloud.CopyDecisionStore
import com.emm.justchill.core.domain.shared.backup.cloud.UndecidedCopies

internal class FirstUploadWait(
    private val undecidedCopies: UndecidedCopies,
    private val copyDecisions: CopyDecisionStore,
    private val published: PublishedHealth,
) {

    suspend fun isNeededFor(userId: String): Boolean {
        val isNeeded: Boolean = undecidedCopies.isAnyFor(userId)
        copyDecisions.setAwaitingDecision(userId, isNeeded)
        published.publish(userId)
        return isNeeded
    }
}

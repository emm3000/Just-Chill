package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.backup.cloud.CopyDecisionStore

class FakeCopyDecisionStore : CopyDecisionStore {

    private val kept: MutableSet<String> = mutableSetOf()
    private val awaiting: MutableSet<String> = mutableSetOf()
    private val names: MutableMap<String, Set<String>> = mutableMapOf()

    override fun hasKeptThisPhone(userId: String): Boolean = userId in kept

    override fun keepThisPhone(userId: String) {
        kept += userId
    }

    override fun isAwaitingDecision(userId: String): Boolean = userId in awaiting

    override fun setAwaitingDecision(userId: String, isAwaiting: Boolean) {
        if (isAwaiting) awaiting += userId else awaiting -= userId
    }

    override fun namesWrittenHere(userId: String): Set<String> = names[userId].orEmpty()

    override fun rememberNameWrittenHere(userId: String, fileName: String) {
        names[userId] = namesWrittenHere(userId) + fileName
    }

    override fun clear(userId: String) {
        kept -= userId
        awaiting -= userId
        names -= userId
    }
}

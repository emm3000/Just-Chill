package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.backup.cloud.CopyDecisionStore

class FakeCopyDecisionStore : CopyDecisionStore {

    private val kept: MutableSet<String> = mutableSetOf()
    private val awaiting: MutableSet<String> = mutableSetOf()
    private val settledUntil: MutableMap<String, Long> = mutableMapOf()
    private val sharedAccounts: MutableSet<String> = mutableSetOf()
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

    override fun copiesSettledUntil(userId: String): Long? = settledUntil[userId]

    override fun settleCopiesUntil(userId: String, epochMillis: Long) {
        settledUntil[userId] = maxOf(epochMillis, settledUntil[userId] ?: epochMillis)
    }

    override fun isAnotherPhoneWriting(userId: String): Boolean = userId in sharedAccounts

    override fun setAnotherPhoneWriting(userId: String, isWriting: Boolean) {
        if (isWriting) sharedAccounts += userId else sharedAccounts -= userId
    }

    override fun clear(userId: String) {
        settledUntil -= userId
        sharedAccounts -= userId
        kept -= userId
        awaiting -= userId
        names -= userId
    }
}

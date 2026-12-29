package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.backup.cloud.CopyOwnershipStore

class FakeCopyOwnershipStore : CopyOwnershipStore {

    private val settledUntil: MutableMap<String, Long> = mutableMapOf()
    private val unsettled: MutableMap<String, Set<Long>> = mutableMapOf()
    private val sharedAccounts: MutableSet<String> = mutableSetOf()

    override fun copiesSettledUntil(userId: String): Long? = settledUntil[userId]

    override fun settleCopiesUntil(userId: String, epochMillis: Long) {
        val moment: Long = maxOf(epochMillis, settledUntil[userId] ?: epochMillis)
        settledUntil[userId] = moment
        unsettled[userId] = unsettledUploads(userId).filter { takenAt: Long -> takenAt > moment }.toSet()
    }

    override fun unsettledUploads(userId: String): Set<Long> = unsettled[userId].orEmpty()

    override fun rememberUnsettledUpload(userId: String, epochMillis: Long) {
        unsettled[userId] = unsettledUploads(userId) + epochMillis
    }

    override fun isAnotherPhoneWriting(userId: String): Boolean = userId in sharedAccounts

    override fun setAnotherPhoneWriting(userId: String, isWriting: Boolean) {
        if (isWriting) sharedAccounts += userId else sharedAccounts -= userId
    }

    override fun clear(userId: String) {
        settledUntil -= userId
        unsettled -= userId
        sharedAccounts -= userId
    }
}

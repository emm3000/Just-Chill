package com.emm.justchill.core.domain.shared.backup.cloud

interface CopyOwnershipStore {

    fun copiesSettledUntil(userId: String): Long?

    fun settleCopiesUntil(userId: String, epochMillis: Long)

    fun unsettledUploads(userId: String): Set<Long>

    fun rememberUnsettledUpload(userId: String, epochMillis: Long)

    fun isAnotherPhoneWriting(userId: String): Boolean

    fun setAnotherPhoneWriting(userId: String, isWriting: Boolean)

    fun clear(userId: String)
}

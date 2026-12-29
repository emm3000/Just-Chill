package com.emm.justchill.core.domain.shared.backup.cloud

interface CopyDecisionStore {

    fun hasKeptThisPhone(userId: String): Boolean

    fun keepThisPhone(userId: String)

    fun isAwaitingDecision(userId: String): Boolean

    fun setAwaitingDecision(userId: String, isAwaiting: Boolean)

    fun namesWrittenHere(userId: String): Set<String>

    fun rememberNameWrittenHere(userId: String, fileName: String)

    fun copiesSettledUntil(userId: String): Long?

    fun settleCopiesUntil(userId: String, epochMillis: Long)

    fun isAnotherPhoneWriting(userId: String): Boolean

    fun setAnotherPhoneWriting(userId: String, isWriting: Boolean)

    fun clear(userId: String)
}

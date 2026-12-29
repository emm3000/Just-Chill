package com.emm.justchill.core.domain.shared.backup.cloud

interface CopyDecisionStore {

    fun hasKeptThisPhone(userId: String): Boolean

    fun keepThisPhone(userId: String)

    fun isAwaitingDecision(userId: String): Boolean

    fun setAwaitingDecision(userId: String, isAwaiting: Boolean)

    fun namesWrittenHere(userId: String): Set<String>

    fun rememberNameWrittenHere(userId: String, fileName: String)

    fun clear(userId: String)
}

package com.emm.justchill.core.domain.shared.backup

interface LedgerCopier {

    suspend fun isCopyPending(): Boolean

    suspend fun copyIfPending()

    suspend fun copyNow()
}

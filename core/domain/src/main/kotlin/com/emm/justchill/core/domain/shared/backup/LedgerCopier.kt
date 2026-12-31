package com.emm.justchill.core.domain.shared.backup

import kotlinx.coroutines.flow.StateFlow

interface LedgerCopier {

    val isCopying: StateFlow<Boolean>

    suspend fun isCopyPending(): Boolean

    suspend fun copyIfPending()

    suspend fun copyNow()

    suspend fun turnOffAndDeleteEveryCopy()
}

package com.emm.justchill.core.domain.transaction

import com.emm.justchill.core.domain.shared.AccountId

interface TransactionStatsRepository {

    suspend fun lastUsedAccountId(): AccountId?
}

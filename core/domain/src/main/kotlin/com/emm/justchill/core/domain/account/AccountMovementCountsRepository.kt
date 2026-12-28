package com.emm.justchill.core.domain.account

import com.emm.justchill.core.domain.shared.AccountId
import kotlinx.coroutines.flow.Flow

interface AccountMovementCountsRepository {

    fun movementCounts(): Flow<Map<AccountId, Int>>
}

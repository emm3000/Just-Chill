package com.emm.justchill.core.database.account

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.domain.account.AccountMovementCountsRepository
import com.emm.justchill.core.domain.shared.AccountId
import kotlinx.coroutines.flow.Flow

class DefaultAccountMovementCountsRepository(private val localDataSource: AccountMovementCountsLocalDataSource) :
    AccountMovementCountsRepository {

    override fun movementCounts(): Flow<Map<AccountId, Int>> = localDataSource.movementCounts().catchAsDomainException()
}

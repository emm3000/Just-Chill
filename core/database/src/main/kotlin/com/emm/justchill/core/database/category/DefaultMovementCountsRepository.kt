package com.emm.justchill.core.database.category

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.domain.category.MovementCounts
import com.emm.justchill.core.domain.category.MovementCountsRepository
import kotlinx.coroutines.flow.Flow

class DefaultMovementCountsRepository(private val localDataSource: MovementCountsLocalDataSource) :
    MovementCountsRepository {

    override fun movementCounts(): Flow<MovementCounts> = localDataSource.movementCounts().catchAsDomainException()
}

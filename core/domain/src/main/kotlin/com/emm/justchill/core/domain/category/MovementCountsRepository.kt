package com.emm.justchill.core.domain.category

import kotlinx.coroutines.flow.Flow

interface MovementCountsRepository {

    fun movementCounts(): Flow<MovementCounts>
}

package com.emm.justchill.core.domain.loan

import kotlinx.coroutines.flow.Flow

interface PersonBalanceRepository {

    fun balancesInBothDirections(): Flow<List<DirectedPersonBalance>>
}

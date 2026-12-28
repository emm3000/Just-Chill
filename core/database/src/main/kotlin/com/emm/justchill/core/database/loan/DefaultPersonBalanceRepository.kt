package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import kotlinx.coroutines.flow.Flow

class DefaultPersonBalanceRepository(private val localDataSource: PersonBalanceLocalDataSource) :
    PersonBalanceRepository {

    override fun balancesInBothDirections(): Flow<List<DirectedPersonBalance>> =
        localDataSource.balancesInBothDirections().catchAsDomainException()
}

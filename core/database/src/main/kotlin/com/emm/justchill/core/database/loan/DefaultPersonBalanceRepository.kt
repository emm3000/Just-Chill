package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.loan.balancesByPersonAndDirection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DefaultPersonBalanceRepository(private val localDataSource: PersonBalanceLocalDataSource) :
    PersonBalanceRepository {

    override fun balancesInBothDirections(): Flow<List<DirectedPersonBalance>> = localDataSource.loansWithLastPayment()
        .map { loans -> loans.balancesByPersonAndDirection() }
        .catchAsDomainException()
}

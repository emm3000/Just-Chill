package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.PersonLoansRepository
import kotlinx.coroutines.flow.Flow

class DefaultPersonLoansRepository(private val localDataSource: PersonLoansLocalDataSource) : PersonLoansRepository {

    override fun loansInBothDirections(personKey: String): Flow<List<LoanWithPayments>> =
        localDataSource.loansWithPayments(personKey).catchAsDomainException()
}

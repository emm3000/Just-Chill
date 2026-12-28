package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.database.shared.safeDbWrite
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.domain.loan.PersonPaymentRepository
import kotlinx.coroutines.flow.Flow

class DefaultPersonPaymentRepository(private val localDataSource: PersonPaymentLocalDataSource) :
    PersonPaymentRepository {

    override fun loansWithPerson(personKey: String, direction: LoanDirection): Flow<LoansWithPerson> =
        localDataSource.loansWithPerson(personKey, direction).catchAsDomainException()

    override suspend fun createTogether(loanPayments: List<LoanPayment>, shownLoans: LoansWithPerson): Unit =
        safeDbWrite { localDataSource.createTogether(loanPayments, shownLoans) }
}

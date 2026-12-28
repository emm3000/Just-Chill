package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.database.shared.ensureRowChanged
import com.emm.justchill.core.database.shared.safeDbRead
import com.emm.justchill.core.database.shared.safeDbWrite
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.flow.Flow

class DefaultLoanPaymentRepository(private val localDataSource: LoanPaymentLocalDataSource) : LoanPaymentRepository {

    override fun byLoan(loanId: LoanId): Flow<List<LoanPayment>> =
        localDataSource.byLoan(loanId.value).catchAsDomainException()

    override fun byId(loanPaymentId: LoanPaymentId): Flow<LoanPayment?> =
        localDataSource.byId(loanPaymentId.value).catchAsDomainException()

    override suspend fun paidSoFar(loanId: LoanId): Money = safeDbRead {
        localDataSource.paidSoFar(loanId.value)
    }

    override suspend fun create(loanPayment: LoanPayment): Unit = safeDbWrite {
        localDataSource.create(loanPayment)
    }

    override suspend fun update(loanPayment: LoanPayment): Unit = safeDbWrite {
        ensureRowChanged(localDataSource.update(loanPayment), entity = "LoanPayment")
    }

    override suspend fun delete(loanPaymentId: LoanPaymentId): Unit = safeDbWrite {
        localDataSource.softDelete(loanPaymentId.value)
    }
}

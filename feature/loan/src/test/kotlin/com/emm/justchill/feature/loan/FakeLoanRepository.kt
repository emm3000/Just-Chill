package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.testing.failedRead
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class FakeLoanRepository(loan: Loan) : LoanRepository {

    private val loans: MutableStateFlow<List<Loan>> = MutableStateFlow(listOf(loan))

    var areReadable: Boolean = true

    override fun byId(loanId: LoanId): Flow<Loan?> = loans.map { stored -> stored.find { it.id == loanId } }

    override fun balancesByPerson(): Flow<List<PersonBalance>> = noneOnceReadable()

    override fun loansWithBalance(personKey: String): Flow<List<LoanBalance>> = noneOnceReadable()

    override suspend fun create(loan: Loan) {
        loans.value += loan
    }

    override suspend fun update(loan: Loan) {
        loans.value = loans.value.map { stored -> if (stored.id == loan.id) loan else stored }
    }

    override suspend fun delete(loanId: LoanId) {
        loans.value = loans.value.filterNot { stored -> stored.id == loanId }
    }

    private fun <T> noneOnceReadable(): Flow<List<T>> = flow {
        if (!areReadable) emitAll(failedRead())
        emit(emptyList())
        awaitCancellation()
    }
}

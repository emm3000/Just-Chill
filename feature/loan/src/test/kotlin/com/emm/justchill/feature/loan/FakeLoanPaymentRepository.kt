package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.testing.failedRead
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

class FakeLoanPaymentRepository(vararg payments: LoanPayment) : LoanPaymentRepository {

    private val stored: MutableStateFlow<List<LoanPayment>> = MutableStateFlow(payments.toList())
    private val isListReadable: MutableStateFlow<Boolean> = MutableStateFlow(true)

    var listReads: Int = 0
        private set

    fun breakListReads() {
        isListReadable.value = false
    }

    fun repairListReads() {
        isListReadable.value = true
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun byLoan(loanId: LoanId): Flow<List<LoanPayment>> = isListReadable
        .flatMapLatest { isReadable -> if (isReadable) stored else failedRead() }
        .map { payments -> payments.filter { it.loanId == loanId } }
        .onStart { listReads++ }

    override fun byId(loanPaymentId: LoanPaymentId): Flow<LoanPayment?> =
        stored.map { payments -> payments.find { it.id == loanPaymentId } }

    override suspend fun paidSoFar(loanId: LoanId): Money =
        stored.value.filter { it.loanId == loanId }.fold(Money.Zero) { paid, payment -> paid + payment.amount }

    override suspend fun create(loanPayment: LoanPayment) {
        stored.value += loanPayment
    }

    override suspend fun update(loanPayment: LoanPayment) {
        stored.value = stored.value.map { payment -> if (payment.id == loanPayment.id) loanPayment else payment }
    }

    override suspend fun delete(loanPaymentId: LoanPaymentId) {
        stored.value = stored.value.filterNot { payment -> payment.id == loanPaymentId }
    }
}

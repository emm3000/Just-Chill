package com.emm.justchill.core.database.loan

import app.cash.sqldelight.Query
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.Loan_payments
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock

class LoanPaymentLocalDataSource(private val ledger: LedgerDatabase, private val clock: Clock) {

    fun byId(paymentId: String): Flow<LoanPayment?> = ledger.observe(
        { loan_paymentsQueries.byId(paymentId) },
    ) { rows: Query<Loan_payments> -> rows.executeAsOneOrNull()?.asEntity()?.asExternalModelOrNull() }

    fun byLoan(loanId: String): Flow<List<LoanPayment>> = ledger.observe(
        { loan_paymentsQueries.byLoan(loanId) },
    ) { rows: Query<Loan_payments> -> rows.executeAsList().asEntity().asExternalModel() }

    suspend fun paidSoFar(loanId: String): Money = ledger.onIo {
        Money(loan_paymentsQueries.paidSoFar(loanId).executeAsOne())
    }

    suspend fun create(loanPayment: LoanPayment) = ledger.onIo {
        val now = clock.nowMillis()
        loan_paymentsQueries.insert(
            paymentId = loanPayment.id.value,
            loanId = loanPayment.loanId.value,
            amount = loanPayment.amount.cents,
            method = loanPayment.method.name,
            paidAt = loanPayment.paidAt.toOccurredAtText(),
            note = loanPayment.note,
            createdAt = now,
            updatedAt = now,
        )
    }

    suspend fun update(loanPayment: LoanPayment): Long = ledger.onIo {
        loan_paymentsQueries.update(
            amount = loanPayment.amount.cents,
            method = loanPayment.method.name,
            paidAt = loanPayment.paidAt.toOccurredAtText(),
            note = loanPayment.note,
            updatedAt = clock.nowMillis(),
            paymentId = loanPayment.id.value,
        ).value
    }

    suspend fun softDelete(paymentId: String) = ledger.onIo {
        val now = clock.nowMillis()
        loan_paymentsQueries.softDelete(deletedAt = now, updatedAt = now, paymentId = paymentId)
    }
}

package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.Loan_payments
import com.emm.justchill.core.database.UndoQueries
import com.emm.justchill.core.database.shared.ioDispatcher
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.withContext
import kotlin.time.Clock

private const val ENTITY: String = "LoanPayment"

class LoanPaymentUndoLocalDataSource(private val database: JustChillDatabase, private val clock: Clock) {

    private val uq: UndoQueries
        get() = database.undoQueries

    suspend fun undoSave(savedTogether: List<LoanPayment>): Unit = withContext(ioDispatcher) {
        val now: Long = clock.nowMillis()
        database.transaction {
            savedTogether.forEach { saved: LoanPayment ->
                ensureAsSaved(saved)
                database.loan_paymentsQueries.softDelete(deletedAt = now, updatedAt = now, paymentId = saved.id.value)
            }
        }
    }

    internal suspend fun delete(paymentId: String): DeletedLoanPayment = withContext(ioDispatcher) {
        val now: Long = clock.nowMillis()
        database.transactionWithResult {
            database.loan_paymentsQueries.byId(paymentId).executeAsOneOrNull()
                ?: throw DomainException.NotFound(ENTITY)
            database.loan_paymentsQueries.softDelete(deletedAt = now, updatedAt = now, paymentId = paymentId)
            readDeleted(paymentId)
        }
    }

    internal suspend fun bringBack(deleted: DeletedLoanPayment): Unit = withContext(ioDispatcher) {
        val now: Long = clock.nowMillis()
        val paymentId: String = deleted.payment.paymentId
        database.transaction {
            if (readDeleted(paymentId) != deleted) throw DomainException.UndoRefused(ENTITY)
            uq.bringBackLoanPayment(updatedAt = now, paymentId = paymentId)
        }
    }

    private fun ensureAsSaved(saved: LoanPayment) {
        val stored: Loan_payments? = uq.loanPaymentRow(saved.id.value).executeAsOneOrNull()
        if (stored == null || !stored.isAsSaved(saved) || !stored.hasLiveLoan()) {
            throw DomainException.UndoRefused(ENTITY)
        }
    }

    private fun Loan_payments.hasLiveLoan(): Boolean = database.loansQueries.byId(loanId).executeAsOneOrNull() != null

    private fun readDeleted(paymentId: String): DeletedLoanPayment {
        val payment: Loan_payments = uq.loanPaymentRow(paymentId).executeAsOne()
        return DeletedLoanPayment(
            payment = payment,
            loan = uq.loanRow(payment.loanId).executeAsOneOrNull(),
            ledgerStamp = uq.ledgerStamp().executeAsOne(),
        )
    }
}

private fun Loan_payments.isAsSaved(saved: LoanPayment): Boolean = this == copy(
    loanId = saved.loanId.value,
    amount = saved.amount.cents,
    method = saved.method.name,
    paidAt = saved.paidAt.toOccurredAtText(),
    note = saved.note,
    updatedAt = createdAt,
    deletedAt = null,
)

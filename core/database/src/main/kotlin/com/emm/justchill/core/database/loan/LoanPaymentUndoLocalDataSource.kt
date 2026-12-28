package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.Loan_payments
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlin.time.Clock

private const val ENTITY: String = "LoanPayment"

class LoanPaymentUndoLocalDataSource(private val ledger: LedgerDatabase, private val clock: Clock) {

    suspend fun undoSave(savedTogether: List<LoanPayment>): Unit = ledger.onIo {
        val now: Long = clock.nowMillis()
        transaction {
            savedTogether.forEach { saved: LoanPayment ->
                ensureAsSaved(saved)
                loan_paymentsQueries.softDelete(deletedAt = now, updatedAt = now, paymentId = saved.id.value)
            }
        }
    }

    internal suspend fun delete(paymentId: String): DeletedLoanPayment = ledger.onIo {
        val now: Long = clock.nowMillis()
        transactionWithResult {
            loan_paymentsQueries.byId(paymentId).executeAsOneOrNull()
                ?: throw DomainException.NotFound(ENTITY)
            loan_paymentsQueries.softDelete(deletedAt = now, updatedAt = now, paymentId = paymentId)
            readDeleted(paymentId)
        }
    }

    internal suspend fun bringBack(deleted: DeletedLoanPayment): Unit = ledger.onIo {
        val now: Long = clock.nowMillis()
        val paymentId: String = deleted.payment.paymentId
        transaction {
            if (readDeleted(paymentId) != deleted) throw DomainException.UndoRefused(ENTITY)
            undoQueries.bringBackLoanPayment(updatedAt = now, paymentId = paymentId)
        }
    }

    private fun JustChillDatabase.ensureAsSaved(saved: LoanPayment) {
        val stored: Loan_payments? = undoQueries.loanPaymentRow(saved.id.value).executeAsOneOrNull()
        if (stored == null || !stored.isAsSaved(saved)) throw DomainException.UndoRefused(ENTITY)
    }

    private fun JustChillDatabase.readDeleted(paymentId: String): DeletedLoanPayment {
        val payment: Loan_payments = undoQueries.loanPaymentRow(paymentId).executeAsOne()
        return DeletedLoanPayment(
            payment = payment,
            loan = undoQueries.loanRow(payment.loanId).executeAsOneOrNull(),
            ledgerStamp = undoQueries.ledgerStamp().executeAsOne(),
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

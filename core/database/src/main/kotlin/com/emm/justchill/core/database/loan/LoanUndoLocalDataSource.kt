package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.Loan_payments
import com.emm.justchill.core.database.Loans
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlin.time.Clock

private const val ENTITY: String = "Loan"

class LoanUndoLocalDataSource(private val ledger: LedgerDatabase, private val clock: Clock) {

    suspend fun undoSave(saved: Loan): Unit = ledger.onIo {
        val now: Long = clock.nowMillis()
        val loanId: String = saved.id.value
        transaction {
            val stored: Loans? = undoQueries.loanRow(loanId).executeAsOneOrNull()
            if (stored == null || !stored.isAsSaved(saved) || livePaymentIds(loanId).isNotEmpty()) {
                throw DomainException.UndoRefused(ENTITY)
            }
            loansQueries.softDelete(deletedAt = now, updatedAt = now, loanId = loanId)
        }
    }

    internal suspend fun delete(loanId: String): DeletedLoan = ledger.onIo {
        val now: Long = clock.nowMillis()
        transactionWithResult {
            loansQueries.byId(loanId).executeAsOneOrNull() ?: throw DomainException.NotFound(ENTITY)
            val paymentIds: List<String> = livePaymentIds(loanId)
            loansQueries.softDelete(deletedAt = now, updatedAt = now, loanId = loanId)
            loan_paymentsQueries.softDeleteByLoan(deletedAt = now, updatedAt = now, loanId = loanId)
            readDeleted(loanId, paymentIds)
        }
    }

    internal suspend fun bringBack(deleted: DeletedLoan): Unit = ledger.onIo {
        val now: Long = clock.nowMillis()
        val loanId: String = deleted.loan.loanId
        transaction {
            if (readDeleted(loanId, deleted.paymentIdsDeletedWithIt) != deleted) {
                throw DomainException.UndoRefused(ENTITY)
            }
            undoQueries.bringBackLoan(updatedAt = now, loanId = loanId)
            deleted.paymentIdsDeletedWithIt.forEach { paymentId: String ->
                undoQueries.bringBackLoanPayment(updatedAt = now, paymentId = paymentId)
            }
        }
    }

    private fun JustChillDatabase.livePaymentIds(loanId: String): List<String> =
        loan_paymentsQueries.byLoan(loanId).executeAsList().map(Loan_payments::paymentId)

    private fun JustChillDatabase.readDeleted(loanId: String, paymentIdsDeletedWithIt: List<String>): DeletedLoan =
        DeletedLoan(
            loan = undoQueries.loanRow(loanId).executeAsOne(),
            paymentIdsDeletedWithIt = paymentIdsDeletedWithIt,
            ledgerStamp = undoQueries.ledgerStamp().executeAsOne(),
        )
}

private fun Loans.isAsSaved(saved: Loan): Boolean = this == copy(
    personName = saved.personName,
    personKey = saved.personKey,
    principal = saved.principal.cents,
    interestBps = saved.interestBps.toLong(),
    totalDue = saved.totalDue.cents,
    note = saved.note,
    lentAt = saved.lentAt.toOccurredAtText(),
    direction = saved.direction.name,
    updatedAt = createdAt,
    deletedAt = null,
)

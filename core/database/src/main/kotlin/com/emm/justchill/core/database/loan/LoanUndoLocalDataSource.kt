package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.Loan_payments
import com.emm.justchill.core.database.Loans
import com.emm.justchill.core.database.UndoQueries
import com.emm.justchill.core.database.shared.ioDispatcher
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.withContext
import kotlin.time.Clock

private const val ENTITY: String = "Loan"

class LoanUndoLocalDataSource(private val database: JustChillDatabase, private val clock: Clock) {

    private val uq: UndoQueries
        get() = database.undoQueries

    suspend fun undoSave(saved: Loan): Unit = withContext(ioDispatcher) {
        val now: Long = clock.nowMillis()
        val loanId: String = saved.id.value
        database.transaction {
            val stored: Loans? = uq.loanRow(loanId).executeAsOneOrNull()
            if (stored == null || !stored.isAsSaved(saved) || livePaymentIds(loanId).isNotEmpty()) {
                throw DomainException.UndoRefused(ENTITY)
            }
            database.loansQueries.softDelete(deletedAt = now, updatedAt = now, loanId = loanId)
        }
    }

    internal suspend fun delete(loanId: String): DeletedLoan = withContext(ioDispatcher) {
        val now: Long = clock.nowMillis()
        database.transactionWithResult {
            database.loansQueries.byId(loanId).executeAsOneOrNull() ?: throw DomainException.NotFound(ENTITY)
            val paymentIds: List<String> = livePaymentIds(loanId)
            database.loansQueries.softDelete(deletedAt = now, updatedAt = now, loanId = loanId)
            database.loan_paymentsQueries.softDeleteByLoan(deletedAt = now, updatedAt = now, loanId = loanId)
            readDeleted(loanId, paymentIds)
        }
    }

    internal suspend fun bringBack(deleted: DeletedLoan): Unit = withContext(ioDispatcher) {
        val now: Long = clock.nowMillis()
        val loanId: String = deleted.loan.loanId
        database.transaction {
            if (readDeleted(loanId, deleted.paymentIdsDeletedWithIt) != deleted) {
                throw DomainException.UndoRefused(ENTITY)
            }
            uq.bringBackLoan(updatedAt = now, loanId = loanId)
            deleted.paymentIdsDeletedWithIt.forEach { paymentId: String ->
                uq.bringBackLoanPayment(updatedAt = now, paymentId = paymentId)
            }
        }
    }

    private fun livePaymentIds(loanId: String): List<String> =
        database.loan_paymentsQueries.byLoan(loanId).executeAsList().map(Loan_payments::paymentId)

    private fun readDeleted(loanId: String, paymentIdsDeletedWithIt: List<String>): DeletedLoan = DeletedLoan(
        loan = uq.loanRow(loanId).executeAsOne(),
        everyPayment = uq.loanPaymentRowsOfLoan(loanId).executeAsList(),
        paymentIdsDeletedWithIt = paymentIdsDeletedWithIt,
        ledgerStamp = uq.ledgerStamp().executeAsOne(),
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

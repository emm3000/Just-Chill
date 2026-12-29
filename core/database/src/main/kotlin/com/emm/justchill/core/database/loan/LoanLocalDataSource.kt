package com.emm.justchill.core.database.loan

import app.cash.sqldelight.Query
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.Loans
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock

class LoanLocalDataSource(private val ledger: LedgerDatabase, private val clock: Clock) {

    fun byId(loanId: String): Flow<Loan?> = ledger.observe({ loansQueries.byId(loanId) }) { rows: Query<Loans> ->
        rows.executeAsOneOrNull()?.asEntity()?.asExternalModelOrNull()
    }

    suspend fun create(loan: Loan): Unit = ledger.onIo {
        val now: Long = clock.nowMillis()
        transaction {
            val isNew: Boolean = undoQueries.loanRow(loan.id.value).executeAsOneOrNull() == null
            if (isNew) {
                loansQueries.insert(loan, now)
            } else if (loansQueries.rewriteUntouched(loan, now) == 0L) {
                throw DomainException.ValidationError(
                    "The loan was already noted and has changed since",
                    ValidationCode.LoanAlreadyNoted,
                )
            }
        }
    }

    suspend fun update(loan: Loan): Long = ledger.onIo {
        loansQueries.updateValues(
            personName = loan.personName,
            personKey = loan.personKey,
            principal = loan.principal.cents,
            interestBps = loan.interestBps.toLong(),
            totalDue = loan.totalDue.cents,
            note = loan.note,
            lentAt = loan.lentAt.toOccurredAtText(),
            updatedAt = clock.nowMillis(),
            loanId = loan.id.value,
        ).value
    }

    suspend fun softDelete(loanId: String) = ledger.onIo {
        val now = clock.nowMillis()
        transaction {
            loansQueries.softDelete(deletedAt = now, updatedAt = now, loanId = loanId)
            loan_paymentsQueries.softDeleteByLoan(deletedAt = now, updatedAt = now, loanId = loanId)
        }
    }
}

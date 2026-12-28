package com.emm.justchill.core.database.loan

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LoansQueries
import com.emm.justchill.core.database.shared.ioDispatcher
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PersonBalance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock

class LoanLocalDataSource(private val emmDatabase: JustChillDatabase, private val clock: Clock) {

    private val lq: LoansQueries
        get() = emmDatabase.loansQueries

    fun byId(loanId: String): Flow<Loan?> = lq.byId(loanId)
        .asFlow()
        .mapToOneOrNull(ioDispatcher)
        .map { row -> row?.asEntity()?.asExternalModelOrNull() }

    fun loansWithBalance(personKey: String): Flow<List<LoanBalance>> = lq
        .loansWithBalance(personKey, LoanDirection.Lent.name)
        .asFlow()
        .mapToList(ioDispatcher)
        .map { list -> list.asLoanBalances() }

    fun balancesByPerson(): Flow<List<PersonBalance>> = lq.balancesByPerson(LoanDirection.Lent.name)
        .asFlow()
        .mapToList(ioDispatcher)
        .map { list -> list.map { it.asExternalModel() } }

    suspend fun create(loan: Loan): Unit = withContext(ioDispatcher) {
        lq.insert(loan, clock.nowMillis())
    }

    suspend fun update(loan: Loan): Long = withContext(ioDispatcher) {
        lq.updateValues(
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

    suspend fun softDelete(loanId: String) = withContext(ioDispatcher) {
        val now = clock.nowMillis()
        emmDatabase.transaction {
            emmDatabase.loansQueries.softDelete(deletedAt = now, updatedAt = now, loanId = loanId)
            emmDatabase.loan_paymentsQueries.softDeleteByLoan(deletedAt = now, updatedAt = now, loanId = loanId)
        }
    }
}

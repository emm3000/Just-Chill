package com.emm.justchill.core.database.backup

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.account.asEntity
import com.emm.justchill.core.database.account.asExternalModel
import com.emm.justchill.core.database.category.asEntity
import com.emm.justchill.core.database.category.asExternalModel
import com.emm.justchill.core.database.limit.asExternalModel
import com.emm.justchill.core.database.limit.save
import com.emm.justchill.core.database.loan.asEntity
import com.emm.justchill.core.database.loan.asExternalModel
import com.emm.justchill.core.database.recurring.asEntity
import com.emm.justchill.core.database.recurring.asExternalModel
import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.database.shared.ioDispatcher
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.safeDbRead
import com.emm.justchill.core.database.shared.safeDbWrite
import com.emm.justchill.core.database.transaction.asEntity
import com.emm.justchill.core.database.transaction.asExternalModel
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock

class SqlDelightSnapshotStore(private val db: JustChillDatabase, private val clock: Clock) : SnapshotStore {

    override suspend fun export(): LocalSnapshot = safeDbRead {
        withContext(ioDispatcher) {
            db.transactionWithResult { db.readLive() }
        }
    }

    override suspend fun restore(snapshot: LocalSnapshot): ImportStats = safeDbWrite {
        withContext(ioDispatcher) {
            db.replaceWith(snapshot, clock.nowMillis())
        }
    }

    override suspend fun latestLocalChangeAt(): Long? = safeDbRead {
        withContext(ioDispatcher) {
            db.backupQueries.latestLocalChange().executeAsOne().updatedAt
        }
    }

    override fun observeLatestLocalChangeAt(): Flow<Long?> = db.backupQueries.latestLocalChange()
        .asFlow()
        .mapToOne(ioDispatcher)
        .map { row -> row.updatedAt }
        .catchAsDomainException()
}

private fun JustChillDatabase.readLive(): LocalSnapshot = LocalSnapshot(
    accounts = accountsQueries.all().executeAsList().asEntity().asExternalModel(),
    categories = categoriesQueries.all().executeAsList().asEntity().asExternalModel(),
    transactions = transactionsQueries.all().executeAsList().asEntity().asExternalModel(),
    recurringMovements = recurring_movementsQueries.selectAllLive().executeAsList().asEntity().asExternalModel(),
    loanDirections = LoanDirection.entries.toSet(),
    loans = loansQueries.all().executeAsList().asEntity().asExternalModel(),
    loanPayments = loan_paymentsQueries.all().executeAsList().asEntity().asExternalModel(),
    monthlyLimits = monthly_limitsQueries.all().executeAsList().asExternalModel(),
)

private fun JustChillDatabase.replaceWith(snapshot: LocalSnapshot, now: Long): ImportStats {
    var restoredTemplates: Int = 0
    var restoredLoanPayments: Int = 0
    transaction {
        transactionsQueries.softDeleteAllLive(deletedAt = now, updatedAt = now)
        if (snapshot.recurringMovements != null) {
            recurring_movementsQueries.softDeleteAllLive(deletedAt = now, updatedAt = now)
        }
        snapshot.loanDirections.forEach { direction: LoanDirection ->
            loan_paymentsQueries.softDeleteLiveInDirection(now, now, direction.name)
            loansQueries.softDeleteLiveInDirection(now, now, direction.name)
        }
        if (snapshot.monthlyLimits != null) {
            monthly_limitsQueries.softDeleteAllLive(deletedAt = now, updatedAt = now)
        }
        categoriesQueries.softDeleteAllLive(deletedAt = now, updatedAt = now)
        accountsQueries.softDeleteAllLive(deletedAt = now, updatedAt = now)

        snapshot.accounts.forEach { account -> restore(account, now) }
        snapshot.categories.forEach { category -> restore(category, now) }
        snapshot.transactions.forEach { transaction -> restore(transaction, now) }
        restoredTemplates = snapshot.recurringMovements?.count { template -> restore(template, now) } ?: 0
        snapshot.loans.forEach { loan -> restore(loan, now) }
        restoredLoanPayments = snapshot.loanPayments.count { payment -> restore(payment, now) }
        snapshot.monthlyLimits?.forEach { limit -> monthly_limitsQueries.save(limit, now) }
    }

    return ImportStats(
        accounts = snapshot.accounts.size,
        categories = snapshot.categories.size,
        transactions = snapshot.transactions.size,
        recurring = restoredTemplates,
        loans = snapshot.loans.size,
        loanPayments = restoredLoanPayments,
        monthlyLimits = snapshot.monthlyLimits?.size ?: 0,
    )
}

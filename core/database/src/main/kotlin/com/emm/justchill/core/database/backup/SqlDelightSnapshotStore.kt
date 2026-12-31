package com.emm.justchill.core.database.backup

import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.account.asExternalModel
import com.emm.justchill.core.database.category.asExternalModel
import com.emm.justchill.core.database.limit.asExternalModel
import com.emm.justchill.core.database.limit.save
import com.emm.justchill.core.database.loan.asEntity
import com.emm.justchill.core.database.loan.asExternalModel
import com.emm.justchill.core.database.recurring.asExternalModel
import com.emm.justchill.core.database.seed.EVERY_SEEDED_ROW_IS_OLDER
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.safeDbRead
import com.emm.justchill.core.database.shared.safeDbWrite
import com.emm.justchill.core.database.transaction.asExternalModel
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import kotlin.time.Clock
import kotlin.time.Instant

class SqlDelightSnapshotStore(private val ledger: LedgerDatabase, private val clock: Clock) : SnapshotStore {

    override suspend fun export(): LocalSnapshot = safeDbRead {
        ledger.onIo { transactionWithResult { readLive() } }
    }

    override suspend fun restore(snapshot: LocalSnapshot, replacing: LocalSnapshot): ImportStats? = safeDbWrite {
        ledger.onIo {
            transactionWithResult {
                val stampedAt: Long = clock.nowMillis()
                if (readLive() == replacing) replaceWith(snapshot, stampedAt) else null
            }
        }
    }

    override suspend fun latestLocalChangeAt(): Long? = safeDbRead {
        ledger.onIo { backupQueries.latestLocalChange().executeAsOne().updatedAt }
    }

    override suspend fun oldestChangeNotCopied(lastReading: Instant?): Instant? = safeDbRead {
        val since: Long = lastReading?.toEpochMilliseconds() ?: EVERY_SEEDED_ROW_IS_OLDER
        val oldest: Long? = ledger.onIo {
            backupQueries.oldestChangeSince(since, countsDeletions = lastReading != null).executeAsOne().updatedAt
        }
        oldest?.let(Instant::fromEpochMilliseconds)
    }
}

private fun JustChillDatabase.readLive(): LocalSnapshot = LocalSnapshot(
    accounts = accountsQueries.all().executeAsList().asExternalModel(),
    categories = categoriesQueries.all().executeAsList().asExternalModel(),
    transactions = transactionsQueries.all().executeAsList().asExternalModel(),
    recurringMovements = recurring_movementsQueries.selectAllLive().executeAsList().asExternalModel(),
    loanDirections = LoanDirection.entries.toSet(),
    loans = loansQueries.all().executeAsList().asEntity().asExternalModel(),
    loanPayments = loan_paymentsQueries.all().executeAsList().asEntity().asExternalModel(),
    monthlyLimits = monthly_limitsQueries.all().executeAsList().asExternalModel(),
)

private fun JustChillDatabase.replaceWith(snapshot: LocalSnapshot, now: Long): ImportStats {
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
    val restoredTemplates: Int = snapshot.recurringMovements?.count { template -> restore(template, now) } ?: 0
    snapshot.loans.forEach { loan -> restore(loan, now) }
    val restoredLoanPayments: Int = snapshot.loanPayments.count { payment -> restore(payment, now) }
    snapshot.monthlyLimits?.forEach { limit -> monthly_limitsQueries.save(limit, now) }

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

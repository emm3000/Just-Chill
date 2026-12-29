package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.RestoredLedger
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakeSnapshotStore(var ledger: LocalSnapshot) : SnapshotStore {

    var onRead: () -> Unit = {}
    var readFailure: DomainException? = null
    var restoreFailure: DomainException? = null
    var writing: CompletableDeferred<Unit> = CompletableDeferred(Unit)
    var restoreCount: Int = 0
        private set

    override suspend fun export(): LocalSnapshot {
        onRead()
        readFailure?.let { failure: DomainException -> throw failure }
        return ledger
    }

    override suspend fun restore(snapshot: LocalSnapshot, replacing: LocalSnapshot): RestoredLedger? {
        if (ledger != replacing) return null
        restoreFailure?.let { failure: DomainException -> throw failure }
        restoreCount++
        ledger = snapshot
        writing.await()
        val stats = ImportStats(
            accounts = snapshot.accounts.size,
            categories = snapshot.categories.size,
            transactions = snapshot.transactions.size,
            recurring = snapshot.recurringMovements.orEmpty().size,
            loans = snapshot.loans.size,
            loanPayments = snapshot.loanPayments.size,
            monthlyLimits = snapshot.monthlyLimits.orEmpty().size,
        )
        return RestoredLedger(stats, stampedAt = 0L)
    }

    override suspend fun latestLocalChangeAt(): Long? = null

    override fun observeLatestLocalChangeAt(): Flow<Long?> = flowOf(null)
}

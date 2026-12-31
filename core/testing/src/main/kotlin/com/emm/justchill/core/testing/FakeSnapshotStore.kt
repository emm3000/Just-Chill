package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.CompletableDeferred
import kotlin.time.Instant

class FakeSnapshotStore(var ledger: LocalSnapshot) : SnapshotStore {

    var changedAt: Long? = null
    var changes: List<Instant> = emptyList()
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

    override suspend fun restore(snapshot: LocalSnapshot, replacing: LocalSnapshot): ImportStats? {
        if (ledger != replacing) return null
        restoreFailure?.let { failure: DomainException -> throw failure }
        restoreCount++
        ledger = snapshot
        writing.await()
        return ImportStats(
            accounts = snapshot.accounts.size,
            categories = snapshot.categories.size,
            transactions = snapshot.transactions.size,
            recurring = snapshot.recurringMovements.orEmpty().size,
            loans = snapshot.loans.size,
            loanPayments = snapshot.loanPayments.size,
            monthlyLimits = snapshot.monthlyLimits.orEmpty().size,
        )
    }

    override suspend fun latestLocalChangeAt(): Long? = changedAt

    override suspend fun oldestChangeNotCopied(lastReading: Instant?): Instant? {
        readFailure?.let { failure: DomainException -> throw failure }
        return changes.filter { change: Instant -> lastReading == null || change >= lastReading }.minOrNull()
    }
}

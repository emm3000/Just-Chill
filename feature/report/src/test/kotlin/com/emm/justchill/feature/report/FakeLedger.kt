package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.MonthLedger
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionTotals
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.failedRead
import com.emm.justchill.core.testing.monthLedgerOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.LocalDate

internal class FakeLedger :
    TransactionRepository,
    MonthLedgerRepository {

    private val stored: MutableStateFlow<List<TransactionWithCategory>> = MutableStateFlow(emptyList())

    var movements: List<TransactionWithCategory> by stored::value
    var isReadable: Boolean = true
    var isFirstDayReadable: Boolean = true
    var gate: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    var startedReads: Int = 0
        private set

    val openReads: Int
        get() = stored.subscriptionCount.value

    private fun <T> read(rows: () -> T): Flow<T> = flow {
        startedReads += 1
        val gateOfThisRead: CompletableDeferred<Unit> = gate
        gateOfThisRead.await()
        stored.collect {
            if (!isReadable) emitAll(failedRead())
            emit(rows())
        }
    }

    private fun between(startInclusive: String, endExclusive: String): List<TransactionWithCategory> =
        movements.filter { it.occurredAt.toString() >= startInclusive && it.occurredAt.toString() < endExclusive }

    override fun observe(month: YearMonth): Flow<MonthLedger> = read { monthLedgerOf(month, movements) }

    override fun fetchAllWithCategoryInRange(
        startInclusive: String,
        endExclusive: String,
    ): Flow<List<TransactionWithCategory>> = read { between(startInclusive, endExclusive) }

    override fun allInRange(startInclusive: String, endExclusive: String): Flow<List<Transaction>> = read {
        between(startInclusive, endExclusive).map { movement: TransactionWithCategory ->
            Transaction(
                transactionId = movement.transactionId,
                type = movement.type,
                amount = movement.amount,
                description = movement.description,
                occurredAt = movement.occurredAt,
                accountId = movement.accountId,
                categoryId = movement.category?.categoryId,
            )
        }
    }

    override fun observeTotals(): Flow<TransactionTotals> =
        read { TransactionTotals(balance = Money.Zero, movementCount = movements.size.toLong()) }

    override suspend fun firstDay(): LocalDate? {
        if (!isFirstDayReadable) failedRead().first()
        return read { movements.minOfOrNull { it.occurredAt.date } }.first()
    }

    override fun fetchAllWithCategory(): Flow<List<TransactionWithCategory>> = notNeeded()

    override suspend fun create(transactionId: TransactionId, transactionInsert: TransactionInsert): Unit = notNeeded()

    override suspend fun find(transactionId: TransactionId): Transaction? = notNeeded()

    override fun observe(transactionId: TransactionId): Flow<Transaction?> = notNeeded()

    override suspend fun update(transactionId: TransactionId, transactionUpdate: TransactionUpdate): Unit = notNeeded()

    override suspend fun countLiveByAccount(accountId: AccountId): Long = notNeeded()

    private fun notNeeded(): Nothing = error("The report never asks for this")
}

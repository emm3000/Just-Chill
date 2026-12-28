package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionTotals
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.failedRead
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

private const val OUTSIDE_HOME: String = "Inicio never asks for this"

internal class FakeTransactionRepository(vararg transactions: Transaction) : TransactionRepository {

    val isReadable: MutableStateFlow<Boolean> = MutableStateFlow(true)
    val ledger: MutableStateFlow<List<Transaction>> = MutableStateFlow(transactions.toList())

    var monthReads: Int = 0
        private set

    override fun allInRange(startInclusive: String, endExclusive: String): Flow<List<Transaction>> {
        monthReads++
        return read { rows -> rows.filter { row -> row.occurredAt.date.toString() in startInclusive..<endExclusive } }
    }

    override fun observeTotals(): Flow<TransactionTotals> =
        read { rows -> TransactionTotals.Empty.copy(movementCount = rows.size.toLong()) }

    override suspend fun create(transactionId: TransactionId, transactionInsert: TransactionInsert): Unit =
        error(OUTSIDE_HOME)

    override suspend fun find(transactionId: TransactionId): Transaction? = error(OUTSIDE_HOME)

    override fun fetchAllWithCategory(): Flow<List<TransactionWithCategory>> = error(OUTSIDE_HOME)

    override fun fetchAllWithCategoryInRange(
        startInclusive: String,
        endExclusive: String,
    ): Flow<List<TransactionWithCategory>> = error(OUTSIDE_HOME)

    override fun observeCategoryUsageCounts(): Flow<Map<CategoryId, Int>> = error(OUTSIDE_HOME)

    override suspend fun update(transactionId: TransactionId, transactionUpdate: TransactionUpdate): Unit =
        error(OUTSIDE_HOME)

    override suspend fun countLiveByAccount(accountId: AccountId): Long = error(OUTSIDE_HOME)

    override suspend fun delete(transactionId: TransactionId): Unit = error(OUTSIDE_HOME)

    override fun searchWithCategory(filter: TransactionFilter): Flow<List<TransactionWithCategory>> =
        error(OUTSIDE_HOME)

    private fun <T> read(rows: (List<Transaction>) -> T): Flow<T> =
        isReadable.flatMapLatest { canRead: Boolean -> if (canRead) ledger.map(rows) else failedRead() }
}

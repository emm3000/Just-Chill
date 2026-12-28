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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transform

private const val OUTSIDE_HOME: String = "Inicio never asks for this"

internal class FakeTransactionRepository(vararg transactions: TransactionWithCategory) : TransactionRepository {

    val isReadable: MutableStateFlow<Boolean> = MutableStateFlow(true)
    val areRowsHeld: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val ledger: MutableStateFlow<List<TransactionWithCategory>> = MutableStateFlow(transactions.toList())

    var ledgerReads: Int = 0
        private set

    override fun fetchAllWithCategory(): Flow<List<TransactionWithCategory>> {
        ledgerReads++
        return read { rows -> rows }
            .combine(areRowsHeld, ::Pair)
            .transform { (rows: List<TransactionWithCategory>, isHeld: Boolean) -> if (!isHeld) emit(rows) }
    }

    override fun allInRange(startInclusive: String, endExclusive: String): Flow<List<Transaction>> = error(OUTSIDE_HOME)

    override fun observeTotals(): Flow<TransactionTotals> =
        read { rows -> TransactionTotals.Empty.copy(movementCount = rows.size.toLong()) }

    override suspend fun create(transactionId: TransactionId, transactionInsert: TransactionInsert): Unit =
        error(OUTSIDE_HOME)

    override suspend fun find(transactionId: TransactionId): Transaction? = error(OUTSIDE_HOME)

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

    private fun <T> read(rows: (List<TransactionWithCategory>) -> T): Flow<T> =
        isReadable.flatMapLatest { canRead: Boolean -> if (canRead) ledger.map(rows) else failedRead() }
}

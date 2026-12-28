package com.emm.justchill.feature.account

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
import kotlinx.coroutines.flow.Flow

internal class FakeMovements(var liveCount: Long = 0L) : TransactionRepository {

    override suspend fun countLiveByAccount(accountId: AccountId): Long = liveCount

    override suspend fun create(transactionId: TransactionId, transactionInsert: TransactionInsert): Unit = notNeeded()

    override suspend fun find(transactionId: TransactionId): Transaction? = notNeeded()

    override fun allInRange(startInclusive: String, endExclusive: String): Flow<List<Transaction>> = notNeeded()

    override fun fetchAllWithCategory(): Flow<List<TransactionWithCategory>> = notNeeded()

    override fun fetchAllWithCategoryInRange(
        startInclusive: String,
        endExclusive: String,
    ): Flow<List<TransactionWithCategory>> = notNeeded()

    override fun observeTotals(): Flow<TransactionTotals> = notNeeded()

    override fun observeCategoryUsageCounts(): Flow<Map<CategoryId, Int>> = notNeeded()

    override suspend fun update(transactionId: TransactionId, transactionUpdate: TransactionUpdate): Unit = notNeeded()

    override suspend fun delete(transactionId: TransactionId): Unit = notNeeded()

    override fun searchWithCategory(filter: TransactionFilter): Flow<List<TransactionWithCategory>> = notNeeded()

    private fun notNeeded(): Nothing = error("Con qué pagas reads no movement")
}

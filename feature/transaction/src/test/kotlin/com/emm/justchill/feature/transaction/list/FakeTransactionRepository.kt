package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionSearch
import com.emm.justchill.core.domain.transaction.TransactionTotals
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private const val OUTSIDE_THE_LIST: String = "the list never asks for this"

internal class FakeTransactionRepository(private val ledger: Flow<List<TransactionWithCategory>>) :
    TransactionRepository {

    override fun fetchAllWithCategory(): Flow<List<TransactionWithCategory>> = ledger

    override fun fetchAllWithCategoryInRange(
        startInclusive: String,
        endExclusive: String,
    ): Flow<List<TransactionWithCategory>> =
        rowsWhere { row -> row.occurredAt.date.toString() in startInclusive..<endExclusive }

    override fun searchWithCategory(filter: TransactionFilter): Flow<List<TransactionWithCategory>> {
        val search = TransactionSearch(filter.query)
        return rowsWhere { row ->
            search.matches(row.description, row.amount, row.category?.name) && filter.keeps(row)
        }
    }

    override fun observeTotals(): Flow<TransactionTotals> =
        ledger.map { rows -> TransactionTotals.Empty.copy(movementCount = rows.size.toLong()) }

    override fun observeCategoryUsageCounts(): Flow<Map<CategoryId, Int>> =
        ledger.map { rows -> rows.mapNotNull { it.category?.categoryId }.groupingBy { it }.eachCount() }

    override suspend fun create(transactionId: TransactionId, transactionInsert: TransactionInsert): Unit =
        error(OUTSIDE_THE_LIST)

    override suspend fun find(transactionId: TransactionId): Transaction? =
        ledger.first().find { row -> row.transactionId == transactionId }?.withoutCategory()

    override fun allInRange(startInclusive: String, endExclusive: String): Flow<List<Transaction>> =
        error(OUTSIDE_THE_LIST)

    override suspend fun update(transactionId: TransactionId, transactionUpdate: TransactionUpdate): Unit =
        error(OUTSIDE_THE_LIST)

    override suspend fun countLiveByAccount(accountId: AccountId): Long = error(OUTSIDE_THE_LIST)

    override suspend fun delete(transactionId: TransactionId): Unit = error(OUTSIDE_THE_LIST)

    private fun rowsWhere(isShown: (TransactionWithCategory) -> Boolean): Flow<List<TransactionWithCategory>> =
        ledger.map { rows -> rows.filter(isShown) }
}

private fun TransactionWithCategory.withoutCategory(): Transaction = Transaction(
    transactionId = transactionId,
    type = type,
    amount = amount,
    description = description,
    occurredAt = occurredAt,
    accountId = accountId,
    categoryId = category?.categoryId,
)

private fun TransactionFilter.keeps(row: TransactionWithCategory): Boolean {
    val hasCategory: Boolean = categoryIds.isEmpty() || row.category?.categoryId in categoryIds
    val isAboveMinimum: Boolean = minAmount?.let { row.amount.cents >= it.cents } ?: true
    val isBelowMaximum: Boolean = maxAmount?.let { row.amount.cents <= it.cents } ?: true
    return hasCategory && isAboveMinimum && isBelowMaximum
}

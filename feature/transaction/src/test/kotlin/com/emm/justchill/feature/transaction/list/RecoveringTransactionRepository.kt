package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionTotals
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.RecoveringRead
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest

internal class RecoveringTransactionRepository(private val ledger: TransactionRepository) :
    TransactionRepository by ledger {

    val totals: RecoveringRead<Unit> = readable()
    val usageCounts: RecoveringRead<Unit> = readable()

    private val months: MutableMap<String, RecoveringRead<Unit>> = mutableMapOf()
    private val searches: MutableMap<String, RecoveringRead<Unit>> = mutableMapOf()

    fun month(month: YearMonth): RecoveringRead<Unit> = months.getOrPut(month.startInclusiveDay(), ::readable)

    fun search(query: String): RecoveringRead<Unit> = searches.getOrPut(query, ::readable)

    override fun fetchAllWithCategoryInRange(
        startInclusive: String,
        endExclusive: String,
    ): Flow<List<TransactionWithCategory>> = months.getOrPut(startInclusive, ::readable)
        .opening(ledger.fetchAllWithCategoryInRange(startInclusive, endExclusive))

    override fun searchWithCategory(filter: TransactionFilter): Flow<List<TransactionWithCategory>> =
        search(filter.query).opening(ledger.searchWithCategory(filter))

    override fun observeTotals(): Flow<TransactionTotals> = totals.opening(ledger.observeTotals())

    override fun observeCategoryUsageCounts(): Flow<Map<CategoryId, Int>> =
        usageCounts.opening(ledger.observeCategoryUsageCounts())
}

private fun readable(): RecoveringRead<Unit> = RecoveringRead(Unit).apply { isReadable = true }

private fun <T> RecoveringRead<Unit>.opening(rows: Flow<T>): Flow<T> = read().flatMapLatest { rows }

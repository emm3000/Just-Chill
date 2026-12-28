package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.transaction.FoundTransactions
import com.emm.justchill.core.domain.transaction.SEARCH_RESULT_LIMIT
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionSearch
import com.emm.justchill.core.domain.transaction.TransactionSearchRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.failedRead
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlin.time.Duration

internal class FakeTransactionSearchRepository(vararg transactions: TransactionWithCategory) :
    TransactionSearchRepository {

    val transactions: MutableStateFlow<List<TransactionWithCategory>> = MutableStateFlow(transactions.toList())
    val isReadable: MutableStateFlow<Boolean> = MutableStateFlow(true)
    val delays: MutableMap<String, Duration> = mutableMapOf()
    val asked: MutableList<TransactionFilter> = mutableListOf()
    val left: MutableList<TransactionFilter> = mutableListOf()

    override fun observe(filter: TransactionFilter): Flow<FoundTransactions> {
        asked += filter
        return isReadable
            .flatMapLatest { canRead: Boolean -> if (canRead) foundBy(filter) else failedRead() }
            .onStart { delay(delays[filter.query] ?: Duration.ZERO) }
            .onCompletion { left += filter }
    }

    private fun foundBy(filter: TransactionFilter): Flow<FoundTransactions> =
        transactions.map { all: List<TransactionWithCategory> ->
            val matches: List<TransactionWithCategory> = all.filter(filter::keeps)
                .sortedByDescending(TransactionWithCategory::occurredAt)
            FoundTransactions(
                newest = matches.take(SEARCH_RESULT_LIMIT),
                newestLeftOutOn = matches.getOrNull(SEARCH_RESULT_LIMIT)?.occurredAt?.date,
            )
        }
}

private fun TransactionFilter.keeps(row: TransactionWithCategory): Boolean {
    val isNamed: Boolean = TransactionSearch(query).matches(row.description, row.amount, row.category?.name)
    val hasCategory: Boolean = categoryIds.isEmpty() || row.category?.categoryId in categoryIds
    val isInRange: Boolean =
        row.amount.cents in (minAmount?.cents ?: Long.MIN_VALUE)..(maxAmount?.cents ?: Long.MAX_VALUE)
    return isNamed && hasCategory && isInRange
}

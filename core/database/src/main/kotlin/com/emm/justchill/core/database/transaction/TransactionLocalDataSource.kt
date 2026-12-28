package com.emm.justchill.core.database.transaction

import app.cash.sqldelight.Query
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import com.emm.justchill.core.database.CompleteTransactions
import com.emm.justchill.core.database.CompleteTransactionsByDateRange
import com.emm.justchill.core.database.CountPerCategory
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.LiveTotals
import com.emm.justchill.core.database.SearchCandidates
import com.emm.justchill.core.database.Transactions
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionSearch
import com.emm.justchill.core.domain.transaction.TransactionTotals
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock

class TransactionLocalDataSource(private val ledger: LedgerDatabase, private val clock: Clock) {

    suspend fun create(transactionId: String, transactionInsert: TransactionInsert): Unit = ledger.onIo {
        val now: Long = clock.nowMillis()
        transaction {
            val isNew: Boolean = undoQueries.transactionRow(transactionId).executeAsOneOrNull() == null
            if (isNew) {
                transactionsQueries.insert(transactionId, transactionInsert, now)
            } else if (transactionsQueries.rewriteUntouched(transactionId, transactionInsert, now) == 0L) {
                throw DomainException.ValidationError(
                    "The movement was already noted and has changed since",
                    ValidationCode.MovementAlreadyNoted,
                )
            }
        }
    }

    fun completeTransactions(): Flow<List<TransactionWithCategory>> = ledger.observe(
        { transactionsQueries.completeTransactions() },
    ) { rows: Query<CompleteTransactions> -> rows.executeAsList().map(CompleteTransactions::asEntity).toDomain() }

    fun completeTransactionsByDateRange(
        startInclusive: String,
        endExclusive: String,
    ): Flow<List<TransactionWithCategory>> = ledger.observe(
        { transactionsQueries.completeTransactionsByDateRange(startInclusive, endExclusive) },
    ) { rows: Query<CompleteTransactionsByDateRange> ->
        rows.executeAsList().map(CompleteTransactionsByDateRange::asEntity).toDomain()
    }

    fun byDateRange(startInclusive: String, endExclusive: String): Flow<List<Transaction>> = ledger.observe(
        { transactionsQueries.transactionsByDateRange(startInclusive, endExclusive) },
    ) { rows: Query<Transactions> -> rows.executeAsList().asEntity().asExternalModel() }

    fun liveTotals(): Flow<TransactionTotals> = ledger.observe(
        { transactionsQueries.liveTotals() },
    ) { rows: Query<LiveTotals> -> rows.executeAsOne().asEntity().toDomain() }

    fun countPerCategory(): Flow<Map<CategoryId, Int>> = ledger.observe(
        { transactionsQueries.countPerCategory() },
    ) { rows: Query<CountPerCategory> -> rows.executeAsList().map(CountPerCategory::asEntity).toDomain() }

    fun newestMatches(filter: TransactionFilter, rowLimit: Int): Flow<List<TransactionWithCategory>> {
        val search = TransactionSearch(filter.query)
        val categoryIds: List<String> = filter.categoryIds.map(CategoryId::value)
        val categoryFilterEmpty: Long = if (categoryIds.isEmpty()) 1L else 0L
        val safeCategoryIds: List<String> = categoryIds.ifEmpty { listOf("") }

        return ledger.observe(
            {
                transactionsQueries.searchCandidates(
                    categoryFilterEmpty = categoryFilterEmpty,
                    categoryIds = safeCategoryIds,
                    minUnbounded = if (filter.minAmount == null) 1L else 0L,
                    minAmount = filter.minAmount?.cents ?: 0L,
                    maxUnbounded = if (filter.maxAmount == null) 1L else 0L,
                    maxAmount = filter.maxAmount?.cents ?: 0L,
                )
            },
        ) { candidates: Query<SearchCandidates> ->
            readNewestMatches(candidates, search, rowLimit).map(SearchCandidates::asEntity).toDomain()
        }
    }

    suspend fun countLiveByAccount(accountId: String): Long = ledger.onIo {
        transactionsQueries.countLiveByAccount(accountId).executeAsOne()
    }

    suspend fun softDelete(transactionId: String) = ledger.onIo {
        val now = clock.nowMillis()
        transactionsQueries.softDelete(deletedAt = now, updatedAt = now, transactionId = transactionId)
    }

    suspend fun find(transactionId: String): Transaction? = ledger.onIo {
        transactionsQueries.find(transactionId).executeAsOneOrNull()?.asEntity()?.asExternalModelOrNull()
    }

    suspend fun update(transactionId: String, transactionUpdate: TransactionUpdate): Long = ledger.onIo {
        transactionsQueries.update(
            type = transactionUpdate.type.name,
            amount = transactionUpdate.amount.cents,
            description = transactionUpdate.description,
            occurredAt = transactionUpdate.occurredAt.toOccurredAtText(),
            transactionId = transactionId,
            accountId = transactionUpdate.accountId.value,
            categoryId = transactionUpdate.categoryId?.value,
            updatedAt = clock.nowMillis(),
        ).value
    }
}

private fun TransactionSearch.matches(candidate: SearchCandidates): Boolean = matches(
    description = candidate.description,
    amount = Money(candidate.amount),
    categoryName = candidate.categoryName,
)

private fun CoroutineScope.readNewestMatches(
    candidates: Query<SearchCandidates>,
    search: TransactionSearch,
    rowLimit: Int,
): List<SearchCandidates> = candidates.execute { cursor: SqlCursor ->
    val matches: MutableList<SearchCandidates> = mutableListOf()
    while (matches.size < rowLimit && cursor.next().value) {
        ensureActive()
        val candidate: SearchCandidates = candidates.mapper(cursor)
        if (search.matches(candidate)) matches += candidate
    }
    QueryResult.Value(matches)
}.value

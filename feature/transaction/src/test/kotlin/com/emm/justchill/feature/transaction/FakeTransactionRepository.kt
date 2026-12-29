package com.emm.justchill.feature.transaction

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionTotals
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

private const val NOT_ASKED_HERE: String = "no screen here asks for this"

internal class FakeTransactionRepository(private val ledger: Flow<List<TransactionWithCategory>>) :
    TransactionRepository {

    override fun fetchAllWithCategory(): Flow<List<TransactionWithCategory>> = ledger

    override fun fetchAllWithCategoryInRange(
        startInclusive: String,
        endExclusive: String,
    ): Flow<List<TransactionWithCategory>> =
        rowsWhere { row -> row.occurredAt.date.toString() in startInclusive..<endExclusive }

    override fun observeTotals(): Flow<TransactionTotals> = error(NOT_ASKED_HERE)

    override suspend fun create(transactionId: TransactionId, transactionInsert: TransactionInsert): Unit =
        error(NOT_ASKED_HERE)

    override suspend fun find(transactionId: TransactionId): Transaction? =
        ledger.first().find { row -> row.transactionId == transactionId }?.withoutCategory()

    override fun observe(transactionId: TransactionId): Flow<Transaction?> = error(NOT_ASKED_HERE)

    override fun allInRange(startInclusive: String, endExclusive: String): Flow<List<Transaction>> =
        error(NOT_ASKED_HERE)

    override suspend fun update(transactionId: TransactionId, transactionUpdate: TransactionUpdate): Unit =
        error(NOT_ASKED_HERE)

    override suspend fun firstDay(): LocalDate? = error(NOT_ASKED_HERE)

    override suspend fun countLiveByAccount(accountId: AccountId): Long = error(NOT_ASKED_HERE)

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

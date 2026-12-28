package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.database.shared.ensureRowChanged
import com.emm.justchill.core.database.shared.safeDbRead
import com.emm.justchill.core.database.shared.safeDbWrite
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
import kotlinx.coroutines.flow.map

class DefaultTransactionRepository(private val localDataSource: TransactionLocalDataSource) : TransactionRepository {

    override suspend fun create(transactionId: TransactionId, transactionInsert: TransactionInsert): Unit =
        safeDbWrite {
            localDataSource.create(transactionId.value, transactionInsert)
        }

    override fun allInRange(startInclusive: String, endExclusive: String): Flow<List<Transaction>> =
        localDataSource.byDateRange(startInclusive, endExclusive).catchAsDomainException()

    override fun fetchAllWithCategory(): Flow<List<TransactionWithCategory>> = localDataSource.completeTransactions()
        .map { it.toDomain() }
        .catchAsDomainException()

    override fun fetchAllWithCategoryInRange(
        startInclusive: String,
        endExclusive: String,
    ): Flow<List<TransactionWithCategory>> =
        localDataSource.completeTransactionsByDateRange(startInclusive, endExclusive)
            .map { it.toDomain() }
            .catchAsDomainException()

    override fun observeTotals(): Flow<TransactionTotals> = localDataSource.liveTotals()
        .map { it.toDomain() }
        .catchAsDomainException()

    override fun observeCategoryUsageCounts(): Flow<Map<CategoryId, Int>> = localDataSource.countPerCategory()
        .map { it.toDomain() }
        .catchAsDomainException()

    override suspend fun update(transactionId: TransactionId, transactionUpdate: TransactionUpdate): Unit =
        safeDbWrite {
            ensureRowChanged(localDataSource.update(transactionId.value, transactionUpdate), entity = "Transaction")
        }

    override suspend fun countLiveByAccount(accountId: AccountId): Long = safeDbRead {
        localDataSource.countLiveByAccount(accountId.value)
    }

    override suspend fun delete(transactionId: TransactionId): Unit = safeDbWrite {
        localDataSource.softDelete(transactionId.value)
    }

    override suspend fun find(transactionId: TransactionId): Transaction? = safeDbRead {
        localDataSource.find(transactionId.value)
    }

    override fun searchWithCategory(filter: TransactionFilter): Flow<List<TransactionWithCategory>> =
        localDataSource.searchTransactions(
            query = filter.query,
            categoryIds = filter.categoryIds.map { it.value }.toSet(),
            minAmountCents = filter.minAmount?.cents,
            maxAmountCents = filter.maxAmount?.cents,
        )
            .map { it.toDomain() }
            .catchAsDomainException()
}

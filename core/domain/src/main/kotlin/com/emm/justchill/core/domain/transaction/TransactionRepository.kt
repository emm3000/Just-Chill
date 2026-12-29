package com.emm.justchill.core.domain.transaction

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.TransactionId
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface TransactionRepository {

    suspend fun create(transactionId: TransactionId, transactionInsert: TransactionInsert)

    suspend fun find(transactionId: TransactionId): Transaction?

    fun observe(transactionId: TransactionId): Flow<Transaction?>

    fun allInRange(startInclusive: String, endExclusive: String): Flow<List<Transaction>>

    fun fetchAllWithCategory(): Flow<List<TransactionWithCategory>>

    fun fetchAllWithCategoryInRange(startInclusive: String, endExclusive: String): Flow<List<TransactionWithCategory>>

    fun observeTotals(): Flow<TransactionTotals>

    suspend fun firstDay(): LocalDate?

    suspend fun update(transactionId: TransactionId, transactionUpdate: TransactionUpdate)

    suspend fun countLiveByAccount(accountId: AccountId): Long
}

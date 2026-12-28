package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.shared.safeDbRead
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.transaction.ComboOccurrence
import com.emm.justchill.core.domain.transaction.FrequentCombo
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import com.emm.justchill.core.domain.transaction.TransactionType

class DefaultTransactionStatsRepository(private val localDataSource: TransactionStatsLocalDataSource) :
    TransactionStatsRepository {

    override suspend fun topUsedCategoryIds(
        type: TransactionType,
        startInclusive: String,
        limit: Int,
    ): List<CategoryId> = safeDbRead {
        localDataSource.topUsedCategoryIds(type, startInclusive, limit.toLong())
    }

    override suspend fun topUsedCombos(
        type: TransactionType,
        startInclusive: String,
        limit: Int,
    ): List<FrequentCombo> = safeDbRead {
        localDataSource.topUsedCombos(type, startInclusive, limit.toLong())
    }

    override suspend fun comboOccurrences(type: TransactionType, startInclusive: String): List<ComboOccurrence> =
        safeDbRead { localDataSource.comboOccurrences(type, startInclusive) }

    override suspend fun lastUsedAccountId(): AccountId? = safeDbRead {
        localDataSource.lastUsedAccountId()
    }
}

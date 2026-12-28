package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.shared.safeDbRead
import com.emm.justchill.core.domain.report.CategoryAmount
import com.emm.justchill.core.domain.report.MonthCategoryAmounts
import com.emm.justchill.core.domain.report.MonthlySectionStats
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.MonthRange
import com.emm.justchill.core.domain.transaction.ComboOccurrence
import com.emm.justchill.core.domain.transaction.FrequentCombo
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import com.emm.justchill.core.domain.transaction.TransactionType

class DefaultTransactionStatsRepository(private val localDataSource: TransactionStatsLocalDataSource) :
    TransactionStatsRepository {

    override suspend fun monthlyAmountByCategory(
        type: TransactionType,
        startInclusive: String,
        endExclusive: String,
    ): List<CategoryAmount> = safeDbRead {
        localDataSource.monthlyAmountByCategory(type, startInclusive, endExclusive)
    }

    override suspend fun monthlyAmountByCategoryForRanges(ranges: List<MonthRange>): List<MonthCategoryAmounts> =
        safeDbRead { localDataSource.monthlyAmountByCategoryForRanges(ranges) }

    override suspend fun monthlyStats(
        type: TransactionType,
        startInclusive: String,
        endExclusive: String,
    ): MonthlySectionStats = safeDbRead {
        localDataSource.monthlyStats(type, startInclusive, endExclusive)
    }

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

package com.emm.justchill.shell

import com.emm.justchill.core.domain.report.CategoryAmount
import com.emm.justchill.core.domain.report.MonthCategoryAmounts
import com.emm.justchill.core.domain.report.MonthlySectionStats
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.MonthRange
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.ComboOccurrence
import com.emm.justchill.core.domain.transaction.FrequentCombo
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import com.emm.justchill.core.domain.transaction.TransactionType

internal class UnreadableTransactionStatsRepository : TransactionStatsRepository {

    private fun refuse(): Nothing = throw DomainException.DatabaseReadError(IllegalStateException("disk I/O error"))

    override suspend fun monthlyAmountByCategory(
        type: TransactionType,
        startInclusive: String,
        endExclusive: String,
    ): List<CategoryAmount> = refuse()

    override suspend fun monthlyAmountByCategoryForRanges(ranges: List<MonthRange>): List<MonthCategoryAmounts> =
        refuse()

    override suspend fun monthlyStats(
        type: TransactionType,
        startInclusive: String,
        endExclusive: String,
    ): MonthlySectionStats = refuse()

    override suspend fun topUsedCategoryIds(
        type: TransactionType,
        startInclusive: String,
        limit: Int,
    ): List<CategoryId> = refuse()

    override suspend fun topUsedCombos(type: TransactionType, startInclusive: String, limit: Int): List<FrequentCombo> =
        refuse()

    override suspend fun comboOccurrences(type: TransactionType, startInclusive: String): List<ComboOccurrence> =
        refuse()

    override suspend fun lastUsedAccountId(): AccountId? = refuse()
}

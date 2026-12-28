package com.emm.justchill.feature.transaction.capture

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

internal const val OUTSIDE_THE_PAD: String = "the pad never asks for this"

internal class PadStats(private val lastUsedAccountId: AccountId?) : TransactionStatsRepository {

    override suspend fun lastUsedAccountId(): AccountId? = lastUsedAccountId

    override suspend fun monthlyAmountByCategory(
        type: TransactionType,
        startInclusive: String,
        endExclusive: String,
    ): List<CategoryAmount> = error(OUTSIDE_THE_PAD)

    override suspend fun monthlyAmountByCategoryForRanges(ranges: List<MonthRange>): List<MonthCategoryAmounts> =
        error(OUTSIDE_THE_PAD)

    override suspend fun monthlyStats(
        type: TransactionType,
        startInclusive: String,
        endExclusive: String,
    ): MonthlySectionStats = error(OUTSIDE_THE_PAD)

    override suspend fun topUsedCategoryIds(
        type: TransactionType,
        startInclusive: String,
        limit: Int,
    ): List<CategoryId> = error(OUTSIDE_THE_PAD)

    override suspend fun topUsedCombos(
        type: TransactionType,
        startInclusive: String,
        limit: Int,
    ): List<FrequentCombo> = error(OUTSIDE_THE_PAD)

    override suspend fun comboOccurrences(type: TransactionType, startInclusive: String): List<ComboOccurrence> =
        error(OUTSIDE_THE_PAD)
}

package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.report.CategoryAmount
import com.emm.justchill.core.domain.report.MonthCategoryAmounts
import com.emm.justchill.core.domain.report.MonthlySectionStats
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.MonthRange
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.ComboOccurrence
import com.emm.justchill.core.domain.transaction.FrequentCombo
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.coroutines.CompletableDeferred

internal class HeldStatsRepository(private val everyMonth: MonthCategoryAmounts) : TransactionStatsRepository {

    private val trendsGate: CompletableDeferred<Unit> = CompletableDeferred()

    fun finishTrends() {
        trendsGate.complete(Unit)
    }

    fun failTrends() {
        trendsGate.completeExceptionally(DomainException.DatabaseReadError(IllegalStateException("disk I/O error")))
    }

    override suspend fun monthlyAmountByCategoryForRanges(ranges: List<MonthRange>): List<MonthCategoryAmounts> {
        trendsGate.await()
        return ranges.map { everyMonth }
    }

    override suspend fun monthlyAmountByCategory(
        type: TransactionType,
        startInclusive: String,
        endExclusive: String,
    ): List<CategoryAmount> = everyMonth.of(type)

    override suspend fun monthlyStats(
        type: TransactionType,
        startInclusive: String,
        endExclusive: String,
    ): MonthlySectionStats = MonthlySectionStats(movementCount = 0, averageAmount = Money.Zero)

    override suspend fun topUsedCategoryIds(
        type: TransactionType,
        startInclusive: String,
        limit: Int,
    ): List<CategoryId> = emptyList()

    override suspend fun topUsedCombos(type: TransactionType, startInclusive: String, limit: Int): List<FrequentCombo> =
        emptyList()

    override suspend fun comboOccurrences(type: TransactionType, startInclusive: String): List<ComboOccurrence> =
        emptyList()

    override suspend fun lastUsedAccountId(): AccountId? = null
}

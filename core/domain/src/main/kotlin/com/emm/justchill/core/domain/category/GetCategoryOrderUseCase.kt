package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.MonthRange
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.foldCaseAndAccents
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

private const val MONTHS_COUNTED: Int = 3

private val mostUsedThenOldest: Comparator<CategoryUsage> = compareByDescending(CategoryUsage::timesUsed)
    .thenByDescending(CategoryUsage::lastUsedAt)
    .thenBy(CategoryUsage::createdAt)
    .thenBy { usage: CategoryUsage -> usage.category.name.foldCaseAndAccents() }

private val lastSavedFirst: Comparator<CategoryUsage> = compareByDescending(CategoryUsage::lastSavedAt)
    .thenByDescending(CategoryUsage::latestMovementAt)

class GetCategoryOrderUseCase(private val categoryUsages: CategoryUsageRepository, private val zone: TimeZone) {

    operator fun invoke(type: CategoryType, month: YearMonth): Flow<CategoryOrder> = categoryUsages
        .usagesOf(type, monthsBefore(month), savedBefore = month.dates().first().atStartOfDayIn(zone))
        .map(::orderOf)

    private fun monthsBefore(month: YearMonth): MonthRange {
        val counted: List<YearMonth> = YearMonth.windowEndingAt(month.previous(), MONTHS_COUNTED)
        return MonthRange(counted.first().startInclusiveDay(), month.startInclusiveDay())
    }

    private fun orderOf(usages: List<CategoryUsage>): CategoryOrder {
        val ordered: List<CategoryUsage> = usages.sortedWith(mostUsedThenOldest)
        val saved: List<CategoryUsage> = ordered.filter { it.lastSavedAt != null }.sortedWith(lastSavedFirst)
        return CategoryOrder(
            categories = ordered.map(CategoryUsage::category),
            lastSavedFirst = saved.map(CategoryUsage::category),
        )
    }
}

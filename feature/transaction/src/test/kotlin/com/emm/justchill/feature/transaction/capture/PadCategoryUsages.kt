package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUsage
import com.emm.justchill.core.domain.category.CategoryUsageRepository
import com.emm.justchill.core.domain.shared.MonthRange
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

internal class PadCategoryUsages(vararg categories: Category) : CategoryUsageRepository {

    val stored: MutableStateFlow<List<Category>> = MutableStateFlow(categories.toList())
    val isReadable: MutableStateFlow<Boolean> = MutableStateFlow(true)
    val monthsAsked: MutableList<MonthRange> = mutableListOf()

    override fun usagesOf(type: CategoryType, months: MonthRange, savedBefore: Instant): Flow<List<CategoryUsage>> {
        monthsAsked += months
        return stored.map { categories: List<Category> ->
            if (!isReadable.value) throw DomainException.DatabaseReadError(IllegalStateException("unreadable"))
            categories.filter { it.categoryType == type }.mapIndexed(::neverUsed)
        }
    }

    private fun neverUsed(position: Int, category: Category): CategoryUsage = CategoryUsage(
        category = category,
        createdAt = Instant.fromEpochSeconds(position.toLong()),
        timesUsed = 0,
        lastUsedAt = null,
        lastSavedAt = null,
        latestMovementAt = null,
    )
}

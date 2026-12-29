package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.category.CategoryUsage
import com.emm.justchill.core.domain.category.CategoryUsageRepository
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.MonthRange
import com.emm.justchill.core.testing.failedRead
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

internal class FakeCategories(vararg categories: Category) :
    CategoryRepository,
    CategoryUsageRepository {

    val stored: MutableStateFlow<List<Category>> = MutableStateFlow(categories.toList())
    val timesUsed: MutableMap<Category, Int> = mutableMapOf()
    val isReadable: MutableStateFlow<Boolean> = MutableStateFlow(true)

    override fun all(): Flow<List<Category>> =
        isReadable.flatMapLatest { canRead: Boolean -> if (canRead) stored else failedRead() }

    override fun usagesOf(type: CategoryType, months: MonthRange, savedBefore: Instant): Flow<List<CategoryUsage>> =
        all().map { categories: List<Category> -> categories.filter { it.categoryType == type }.map(::usageOf) }

    private fun usageOf(category: Category): CategoryUsage = CategoryUsage(
        category = category,
        createdAt = Instant.fromEpochSeconds(0L),
        timesUsed = timesUsed[category] ?: 0,
        lastUsedAt = null,
        lastSavedAt = null,
        latestMovementAt = null,
    )

    override suspend fun create(categoryUpsert: CategoryUpsert): Unit = notNeeded()

    override suspend fun update(categoryId: CategoryId, categoryUpdate: CategoryUpdate): Unit = notNeeded()

    override suspend fun delete(categoryId: CategoryId): Unit = notNeeded()

    private fun notNeeded(): Nothing = error("The search never asks for this")
}

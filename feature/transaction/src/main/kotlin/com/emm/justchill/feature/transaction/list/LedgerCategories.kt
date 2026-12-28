package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.transaction.TransactionFilter

internal data class LedgerCategories(val categories: List<Category>, val usageCounts: Map<CategoryId, Int>) {

    fun toFilterState(filter: TransactionFilter): CategoryFilterState {
        val activeId: CategoryId? = filter.categoryIds.firstOrNull()
        return CategoryFilterState(
            activeCategory = categories.firstOrNull { it.categoryId == activeId }
                ?.let { active: Category -> ActiveCategoryInfo(active.categoryId.value, active.name) },
            sheetItems = categories
                .sortedWith(
                    compareByDescending<Category> { usageCounts[it.categoryId] ?: 0 }
                        .thenBy { it.name.lowercase() },
                )
                .map { category: Category -> category.toSheetItem(isActive = category.categoryId == activeId) },
            incomeCount = categories.count { it.categoryType == CategoryType.Income },
            spendCount = categories.count { it.categoryType == CategoryType.Spend },
        )
    }
}

internal data class CategoryFilterState(
    val activeCategory: ActiveCategoryInfo?,
    val sheetItems: List<CategorySheetItem>,
    val incomeCount: Int,
    val spendCount: Int,
)

internal fun TransactionFilter.withoutDeletedCategory(categories: List<Category>): TransactionFilter {
    val liveIds: Set<CategoryId> = categories.map(Category::categoryId).toSet()
    val activeId: CategoryId? = categoryIds.firstOrNull()
    return if (activeId == null || activeId in liveIds) this else copy(categoryIds = emptySet())
}

internal fun TransactionFilter.togglingCategory(id: CategoryId): TransactionFilter =
    copy(categoryIds = if (id in categoryIds) emptySet() else setOf(id))

private fun Category.toSheetItem(isActive: Boolean): CategorySheetItem = CategorySheetItem(
    id = categoryId.value,
    name = name,
    iconId = icon,
    colorId = color,
    type = categoryType,
    isActive = isActive,
)

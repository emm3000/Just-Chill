package com.emm.justchill.feature.category.categories

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.MovementCounts
import com.emm.justchill.feature.category.movementCountText
import java.text.Collator
import java.util.Locale

data class CountedCategories(val categories: List<Category>, val counts: MovementCounts) {

    private val mostUsedFirst: Comparator<Category> =
        compareByDescending(::movementCountOf).thenBy(spanishOrder(), Category::name)

    fun rowsOf(type: CategoryType): List<CategoryRowUi> = categories
        .filter { category: Category -> category.categoryType == type }
        .sortedWith(mostUsedFirst)
        .map(::rowOf)

    fun uncategorizedCountOf(type: CategoryType): String? = when (type) {
        CategoryType.Spend -> counts.uncategorizedSpends.takeIf { count: Int -> count > 0 }?.let(::movementCountText)
        CategoryType.Income -> null
    }

    private fun rowOf(category: Category): CategoryRowUi = CategoryRowUi(
        categoryId = category.categoryId.value,
        name = category.name,
        iconId = category.icon,
        colorId = category.color,
        movementCount = movementCountText(movementCountOf(category)),
    )

    private fun movementCountOf(category: Category): Int = counts.byCategory[category.categoryId] ?: 0
}

private fun spanishOrder(): Collator =
    Collator.getInstance(Locale.forLanguageTag("es")).apply { strength = Collator.PRIMARY }

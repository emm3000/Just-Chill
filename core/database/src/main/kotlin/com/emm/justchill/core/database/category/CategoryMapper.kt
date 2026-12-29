package com.emm.justchill.core.database.category

import com.emm.justchill.core.database.Categories
import com.emm.justchill.core.database.shared.enumValueOrNull
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId

fun Categories.asExternalModelOrNull(): Category? {
    val parsedType: CategoryType = enumValueOrNull<CategoryType>(categoryType) ?: return null
    return Category(
        categoryId = CategoryId(categoryId),
        name = name,
        icon = icon,
        color = color,
        categoryType = parsedType,
    )
}

fun List<Categories>.asExternalModel(): List<Category> = mapNotNull(Categories::asExternalModelOrNull)

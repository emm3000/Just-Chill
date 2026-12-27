package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId

internal fun categoryFixture(
    id: String,
    name: String = id,
    type: CategoryType = CategoryType.Spend,
    color: String = "red",
): Category = Category(
    categoryId = CategoryId(id),
    name = name,
    icon = "restaurant",
    color = color,
    categoryType = type,
)

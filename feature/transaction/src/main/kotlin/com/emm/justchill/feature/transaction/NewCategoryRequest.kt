package com.emm.justchill.feature.transaction

import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.canNameNewCategory
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.category.SelectableCategory

data class NewCategoryRequest(val type: CategoryType, val name: String, val amountToSave: Money?)

internal fun requestNewCategory(
    query: String,
    type: CategoryType,
    categoriesOfItsType: List<SelectableCategory>,
    amountToSave: Money?,
): NewCategoryRequest {
    val canCreateIt: Boolean = canNameNewCategory(query, categoriesOfItsType.map(SelectableCategory::name))

    return NewCategoryRequest(
        type = type,
        name = if (canCreateIt) query.trim().replaceFirstChar(Char::uppercaseChar) else "",
        amountToSave = amountToSave,
    )
}

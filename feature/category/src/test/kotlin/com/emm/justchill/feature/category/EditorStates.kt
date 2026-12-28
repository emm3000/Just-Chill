package com.emm.justchill.feature.category

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.feature.category.editcategory.EditCategoryPage
import com.emm.justchill.feature.category.editcategory.EditCategorySheet
import com.emm.justchill.feature.category.editcategory.EditCategoryUiState
import com.emm.justchill.feature.category.form.CategoryFormUi

internal fun formOf(category: Category): CategoryFormUi =
    CategoryFormUi(start = CategoryUpdate(category.name, category.icon, category.color))

internal fun editing(
    form: CategoryFormUi = formOf(food),
    movementCount: Int? = 142,
    sheet: EditCategorySheet? = null,
): EditCategoryUiState = EditCategoryUiState(EditCategoryPage.Editing(form, movementCount, sheet))

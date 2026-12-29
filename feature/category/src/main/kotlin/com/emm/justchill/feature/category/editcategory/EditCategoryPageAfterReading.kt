package com.emm.justchill.feature.category.editcategory

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.feature.category.form.CategoryFormUi

internal fun EditCategoryPage.afterReading(category: Category?, movementCount: Int): EditCategoryPage {
    val editing: EditCategoryPage.Editing? = this as? EditCategoryPage.Editing
    if (category == null) return if (editing?.isDeleting == true) this else EditCategoryPage.Gone
    val start = CategoryUpdate(name = category.name, icon = category.icon, color = category.color)
    return editing?.copy(form = editing.form.withStart(start), movementCount = movementCount)
        ?: EditCategoryPage.Editing(CategoryFormUi(start), movementCount)
}

internal fun EditCategoryPage.afterFailedRead(): EditCategoryPage = when (this) {
    is EditCategoryPage.Editing -> copy(movementCount = null)

    EditCategoryPage.Loading, EditCategoryPage.Gone, is EditCategoryPage.Unreadable ->
        EditCategoryPage.Unreadable(isRetrying = false)
}

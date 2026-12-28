package com.emm.justchill.feature.category

import com.emm.justchill.core.domain.category.Category

data class CategoryEditUi(
    val category: Category,
    val name: String = category.name,
    val isSaving: Boolean = false,
    val failureMessage: String? = null,
    val failureCount: Int = 0,
) {
    fun withFailure(message: String): CategoryEditUi =
        copy(isSaving = false, failureMessage = message, failureCount = failureCount + 1)
}

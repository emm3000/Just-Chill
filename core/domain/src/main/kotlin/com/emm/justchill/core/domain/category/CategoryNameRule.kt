package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.shared.foldCaseAndAccents

private const val NAME_OF_NO_CATEGORY: String = "Sin categoría"
private const val ENYE: String = "ñ"

internal fun ensureNameIsUsable(name: String, type: CategoryType, categories: List<Category>) {
    if (name.isSameNameAs(NAME_OF_NO_CATEGORY)) {
        throw DomainException.ValidationError("The name stands for no category", ValidationCode.CategoryNameReserved)
    }
    if (categories.any { category: Category -> category.categoryType == type && category.isNamed(name) }) {
        throw DomainException.ValidationError(
            "A category of this type has that name",
            ValidationCode.CategoryNameTaken,
        )
    }
}

internal fun Category.isNamed(other: String): Boolean = name.isSameNameAs(other)

private fun String.isSameNameAs(other: String): Boolean = foldedKeepingEnye() == other.foldedKeepingEnye()

private fun String.foldedKeepingEnye(): String =
    trim().lowercase().split(ENYE).joinToString(ENYE) { part: String -> part.foldCaseAndAccents() }

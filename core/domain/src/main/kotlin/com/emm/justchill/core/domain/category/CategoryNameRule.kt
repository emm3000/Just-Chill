package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.shared.foldCaseAndAccents

private const val NAME_OF_NO_CATEGORY: String = "Sin categoría"
private const val ENYE: String = "ñ"

fun canNameNewCategory(name: String, namesOfItsType: List<String>): Boolean =
    name.isNotBlank() && refusalOf(name, namesOfItsType) == null

internal fun ensureNameIsUsable(name: String, type: CategoryType, categories: List<Category>) {
    val namesOfItsType: List<String> =
        categories.filter { category: Category -> category.categoryType == type }.map(Category::name)
    refusalOf(name, namesOfItsType)?.let { refusal: DomainException.ValidationError -> throw refusal }
}

private fun refusalOf(name: String, namesOfItsType: List<String>): DomainException.ValidationError? = when {
    name.isReserved() ->
        DomainException.ValidationError("The name stands for no category", ValidationCode.CategoryNameReserved)

    namesOfItsType.any { taken: String -> taken.isSameNameAs(name) } ->
        DomainException.ValidationError("A category of this type has that name", ValidationCode.CategoryNameTaken)

    else -> null
}

internal fun Category.isNamed(other: String): Boolean = name.isSameNameAs(other)

private fun String.isReserved(): Boolean = isSameNameAs(NAME_OF_NO_CATEGORY)

private fun String.isSameNameAs(other: String): Boolean = foldedKeepingEnye() == other.foldedKeepingEnye()

private fun String.foldedKeepingEnye(): String =
    trim().lowercase().split(ENYE).joinToString(ENYE) { part: String -> part.foldCaseAndAccents() }

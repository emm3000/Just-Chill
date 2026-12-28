package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.shared.foldCaseAndAccents

internal fun List<Category>.refuseRepeatedName(name: String, type: CategoryType) {
    if (none { category: Category -> category.categoryType == type && category.isNamed(name) }) return
    throw DomainException.ValidationError("A category of this type has that name", ValidationCode.CategoryNameTaken)
}

internal fun Category.isNamed(other: String): Boolean =
    name.trim().foldCaseAndAccents() == other.trim().foldCaseAndAccents()

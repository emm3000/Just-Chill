package com.emm.justchill.feature.category

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId

internal val food: Category = category("food", "Comida", icon = "food", color = "orange")
internal val transport: Category = category("transport", "Transporte", icon = "taxi", color = "blue")
internal val salary: Category =
    category("salary", "Sueldo", icon = "payments", color = "green", type = CategoryType.Income)

internal fun category(
    id: String,
    name: String,
    icon: String = "taxi",
    color: String = "green",
    type: CategoryType = CategoryType.Spend,
): Category = Category(CategoryId(id), name, icon, color, type)

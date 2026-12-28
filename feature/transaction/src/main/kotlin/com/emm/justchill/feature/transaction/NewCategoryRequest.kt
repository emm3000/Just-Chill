package com.emm.justchill.feature.transaction

import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.Money

data class NewCategoryRequest(val type: CategoryType, val name: String, val amountToSave: Money?)

package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.CategoryId

data class MovementCounts(val byCategory: Map<CategoryId, Int>, val uncategorizedSpends: Int)

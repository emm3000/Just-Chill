package com.emm.justchill.shell

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.testing.RecoveringRead
import kotlinx.coroutines.flow.Flow

internal class RecoveringCategoryRepository(
    stored: CategoryRepository,
    private val categories: RecoveringRead<List<Category>>,
) : CategoryRepository by stored {

    override fun all(): Flow<List<Category>> = categories.read()
}

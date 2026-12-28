package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.testing.RecoveringRead
import kotlinx.coroutines.flow.Flow

internal class RecoveringCategoryRepository(private val categories: RecoveringRead<List<Category>>) :
    CategoryRepository by FakeCategoryRepository() {

    override fun all(): Flow<List<Category>> = categories.read()
}

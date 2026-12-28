package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.CategoryId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

internal class FakeCategoryRepository(vararg categories: Category) : CategoryRepository {

    private val stored: MutableStateFlow<List<Category>> = MutableStateFlow(categories.toList())

    override fun all(): Flow<List<Category>> = stored

    override suspend fun create(categoryUpsert: CategoryUpsert): Unit = error("the list never creates a category")

    override suspend fun count(): Long = stored.first().size.toLong()

    override suspend fun update(categoryId: CategoryId, categoryUpdate: CategoryUpdate): Unit =
        error("the list never edits a category")

    override suspend fun delete(categoryId: CategoryId): Unit =
        stored.update { categories -> categories.filterNot { it.categoryId == categoryId } }
}

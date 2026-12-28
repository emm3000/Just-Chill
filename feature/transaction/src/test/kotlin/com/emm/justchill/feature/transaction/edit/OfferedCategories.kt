package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.CategoryId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

private const val ONLY_READ: String = "the editor only reads categories"

internal class OfferedCategories(private val stored: MutableStateFlow<List<Category>>) : CategoryRepository {

    override fun all(): Flow<List<Category>> = stored

    override suspend fun create(categoryUpsert: CategoryUpsert): Unit = error(ONLY_READ)

    override suspend fun count(): Long = error(ONLY_READ)

    override suspend fun update(categoryId: CategoryId, categoryUpdate: CategoryUpdate): Unit = error(ONLY_READ)

    override suspend fun delete(categoryId: CategoryId): Unit = error(ONLY_READ)
}

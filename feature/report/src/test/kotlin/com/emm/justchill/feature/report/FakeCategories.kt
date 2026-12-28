package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.CategoryId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeCategories(categories: List<Category>) : CategoryRepository {

    private val stored: MutableStateFlow<List<Category>> = MutableStateFlow(categories)

    var categories: List<Category> by stored::value

    override fun all(): Flow<List<Category>> = stored

    override suspend fun create(categoryUpsert: CategoryUpsert): Unit = notNeeded()

    override suspend fun count(): Long = notNeeded()

    override suspend fun update(categoryId: CategoryId, categoryUpdate: CategoryUpdate): Unit = notNeeded()

    override suspend fun delete(categoryId: CategoryId): Unit = notNeeded()

    private fun notNeeded(): Nothing = error("The report never asks for this")
}

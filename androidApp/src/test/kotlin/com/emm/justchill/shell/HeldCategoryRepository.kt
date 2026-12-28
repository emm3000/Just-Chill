package com.emm.justchill.shell

import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryUpsert

internal class HeldCategoryRepository(private val stored: CategoryRepository, private val answer: HeldAnswer) :
    CategoryRepository by stored {

    override suspend fun create(categoryUpsert: CategoryUpsert) {
        stored.create(categoryUpsert)
        answer.awaitRelease()
    }
}

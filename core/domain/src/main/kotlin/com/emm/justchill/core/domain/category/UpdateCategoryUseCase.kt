package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.shared.error.asDatabaseWrite
import kotlinx.coroutines.flow.first

class UpdateCategoryUseCase(private val repository: CategoryRepository) {

    suspend operator fun invoke(categoryId: CategoryId, categoryUpdate: CategoryUpdate) {
        val trimmed: String = categoryUpdate.name.trim()
        if (trimmed.isEmpty()) {
            throw DomainException.ValidationError("Name cannot be empty", ValidationCode.NameRequired)
        }
        asDatabaseWrite {
            ensureNameCanChange(categoryId, trimmed)
            repository.update(categoryId, categoryUpdate.copy(name = trimmed))
        }
    }

    private suspend fun ensureNameCanChange(categoryId: CategoryId, name: String) {
        val categories: List<Category> = repository.all().first()
        val edited: Category = categories.firstOrNull { category: Category -> category.categoryId == categoryId }
            ?: throw DomainException.NotFound("Category")
        if (!edited.isNamed(name)) ensureNameIsUsable(name, edited.categoryType, categories)
    }
}

package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.SearchTerm
import com.emm.justchill.core.presentation.category.SelectableCategory

sealed interface SearchCategories {

    data object Loading : SearchCategories

    data object Unreadable : SearchCategories

    data class Read(val categories: List<SelectableCategory>) : SearchCategories {

        val ids: Set<CategoryId>
            get() = categories.map(SelectableCategory::categoryId).toSet()

        fun matching(type: CategoryType, query: String): List<SelectableCategory> {
            val term = SearchTerm(query)
            return categories.filter { category: SelectableCategory ->
                category.categoryType == type && term.isFoundIn(category.name)
            }
        }
    }
}

package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.SearchTerm
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.feature.home.ReadFailure

sealed interface SearchCategories {

    data object Reading : SearchCategories

    data class Unreadable(val failure: ReadFailure) : SearchCategories

    data class Read(val categories: List<SelectableCategory>) : SearchCategories {

        val ids: Set<CategoryId>
            get() = categories.map(SelectableCategory::categoryId).toSet()

        fun matching(type: CategoryType, query: String): List<SelectableCategory> {
            val term = SearchTerm(query)
            return categories
                .filter { category: SelectableCategory ->
                    category.categoryType == type && term.isFoundIn(category.name)
                }
                .sortedBy { category: SelectableCategory -> category.name.lowercase() }
        }
    }
}

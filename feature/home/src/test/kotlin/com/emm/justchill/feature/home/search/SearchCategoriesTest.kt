package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.category.toSelectable
import com.emm.justchill.feature.home.foodCategory
import com.emm.justchill.feature.home.salaryCategory
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchCategoriesTest {

    private val categories = SearchCategories.Read(
        listOf(carCategory, salaryCategory, foodCategory.copy(name = "Café")).map(Category::toSelectable),
    )

    @Test
    fun `the categories of a type keep the order they came in, also while a word is typed`() {
        assertEquals(listOf("Transporte", "Café"), namesOf(CategoryType.Spend, ""))
        assertEquals(listOf("Transporte", "Café"), namesOf(CategoryType.Spend, "a"))
    }

    @Test
    fun `a category is found without its accents`() {
        assertEquals(listOf("Café"), namesOf(CategoryType.Spend, "cafe"))
    }

    private fun namesOf(type: CategoryType, query: String): List<String> =
        categories.matching(type, query).map(SelectableCategory::name)
}

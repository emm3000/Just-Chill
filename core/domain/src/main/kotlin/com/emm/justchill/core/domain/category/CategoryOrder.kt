package com.emm.justchill.core.domain.category

data class CategoryOrder(val categories: List<Category>, private val lastSavedFirst: List<Category>) {

    fun chips(chipCount: Int): List<Category> {
        require(chipCount >= 1) { "There is no room for a chip" }
        if (categories.size <= chipCount) return categories
        val steadyChips: List<Category> = categories.take(chipCount - 1)
        val nextInOrder: Category = categories[chipCount - 1]
        val lastChip: Category = lastSavedFirst.firstOrNull { it !in steadyChips } ?: nextInOrder
        return steadyChips + lastChip
    }
}

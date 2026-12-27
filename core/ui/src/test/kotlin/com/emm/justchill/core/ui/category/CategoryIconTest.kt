package com.emm.justchill.core.ui.category

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.presentation.category.CategoryIcon
import com.emm.justchill.core.presentation.category.SelectableCategory
import kotlin.test.Test
import kotlin.test.assertEquals

class CategoryIconTest {

    @Test
    fun `every catalog icon draws a vector`() {
        val drawn: List<ImageVector> = CategoryIcon.entries.map(CategoryIcon::icon)

        assertEquals(CategoryIcon.entries.size, drawn.size)
    }

    @Test
    fun `an icon draws the vector it always drew`() {
        assertEquals(
            listOf(Icons.Rounded.LocalPizza, Icons.Rounded.AccountBalance, Icons.Rounded.AccountBalance),
            listOf(CategoryIcon.Pizza.icon, CategoryIcon.Mortgage.icon, CategoryIcon.Loan.icon),
        )
    }

    @Test
    fun `a stored category draws its icon, and an unknown id the first icon`() {
        assertEquals(
            listOf(Icons.Rounded.LocalPizza, Icons.Rounded.Restaurant),
            listOf(categoryWithIcon("pizza").resolvedIcon, categoryWithIcon("nope").resolvedIcon),
        )
    }

    private fun categoryWithIcon(iconId: String): SelectableCategory = SelectableCategory(
        categoryId = CategoryId("food"),
        name = "Comida",
        iconId = iconId,
        categoryType = CategoryType.Spend,
        colorId = "red",
    )
}

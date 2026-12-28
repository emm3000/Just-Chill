package com.emm.justchill.feature.category.categories

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.MovementCounts
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.category.food
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class CategoriesScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<CategoriesIntent> = mutableListOf()

    @Test
    fun `a row says its movements and opens its category`() {
        render(CategoriesUiState(counted = counted(food)))

        composeRule.onNode(hasText("Comida") and hasText("142 movimientos")).performClick()

        assertEquals(listOf<CategoriesIntent>(CategoriesIntent.CategoryClicked("food")), intents)
    }

    @Test
    fun `a row says that a tap edits it`() {
        render(CategoriesUiState(counted = counted(food)))

        composeRule.onNode(hasText("Comida")).assert(
            SemanticsMatcher("says Editar") { node: SemanticsNode ->
                node.config[SemanticsActions.OnClick].label == "Editar"
            },
        )
    }

    @Test
    fun `the row of what has no category opens nothing`() {
        render(CategoriesUiState(counted = counted(food)))

        composeRule.onNode(hasText("Comida")).assertHasClickAction()
        composeRule.onNode(hasText("Sin categoría") and hasText("1 movimiento")).assertHasNoClickAction()
    }

    @Test
    fun `the control says which list is on screen`() {
        render(CategoriesUiState(shownType = CategoryType.Income, counted = counted(food)))

        composeRule.onNodeWithText("Ingresos").assertIsSelected()
        composeRule.onNodeWithText("Gastos").performClick()

        assertEquals(listOf<CategoriesIntent>(CategoriesIntent.TypePicked(CategoryType.Spend)), intents)
    }

    @Test
    fun `an empty list offers to make its first category`() {
        render(CategoriesUiState(shownType = CategoryType.Income, counted = counted(food)))

        composeRule.onNodeWithText("Sin categorías de ingreso").assertIsDisplayed()
        composeRule.onNodeWithText("Crear una categoría").performClick()

        assertEquals(listOf<CategoriesIntent>(CategoriesIntent.AddCategoryClicked), intents)
    }

    @Test
    fun `movements with no category are told above an empty list`() {
        render(CategoriesUiState(counted = counted()))

        composeRule.onNode(hasText("Sin categoría") and hasText("1 movimiento")).assertIsDisplayed()
        composeRule.onNodeWithText("Sin categorías de gasto").assertIsDisplayed()
    }

    @Test
    fun `a new category starts from the header`() {
        render(CategoriesUiState(counted = counted(food)))

        composeRule.onNodeWithContentDescription("Nueva categoría").performClick()

        assertEquals(listOf<CategoriesIntent>(CategoriesIntent.AddCategoryClicked), intents)
    }

    @Test
    fun `rows that could not be read again say so above themselves`() {
        render(CategoriesUiState(counted = counted(food), failedRead = FailedRead.Stopped))

        composeRule.onNodeWithText("No pudimos volver a leer tus categorías.", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Comida").assertIsDisplayed()
    }

    private fun counted(vararg categories: Category): CountedCategories = CountedCategories(
        categories.toList(),
        MovementCounts(byCategory = mapOf(food.categoryId to 142), uncategorizedSpends = 1),
    )

    private fun render(state: CategoriesUiState) {
        composeRule.setContent {
            EmmTheme { CategoriesScreen(state = state, onIntent = { intents += it }, onBack = {}) }
        }
    }
}

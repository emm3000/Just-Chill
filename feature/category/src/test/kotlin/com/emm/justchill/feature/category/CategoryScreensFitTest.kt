package com.emm.justchill.feature.category

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.MovementCounts
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.category.addcategory.AddCategoryScreen
import com.emm.justchill.feature.category.addcategory.AddCategoryUiState
import com.emm.justchill.feature.category.categories.CategoriesScreen
import com.emm.justchill.feature.category.categories.CategoriesUiState
import com.emm.justchill.feature.category.categories.CountedCategories
import com.emm.justchill.feature.category.categories.FailedRead
import com.emm.justchill.feature.category.editcategory.EditCategoryPage
import com.emm.justchill.feature.category.editcategory.EditCategoryScreen
import com.emm.justchill.feature.category.editcategory.EditCategorySheet
import com.emm.justchill.feature.category.editcategory.EditCategoryUiState
import com.emm.justchill.feature.category.form.CategoryDraft
import com.emm.justchill.feature.category.form.CategoryFormUi
import com.emm.justchill.feature.category.form.CategoryWriteFailure
import com.emm.justchill.feature.category.form.WriteAttempt
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.3f)
class CategoryScreensFitTest(private val theme: String, private val isDark: Boolean) {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val failed: WriteAttempt = WriteAttempt().failedWith(CategoryWriteFailure.NotWritten)
    private val longNamed: Category = category("care", "Cuidado personal, salud y seguros de la familia")
    private val reserved: WriteAttempt = WriteAttempt().failedWith(CategoryWriteFailure.NameReserved)
    private val repeated: WriteAttempt = WriteAttempt().failedWith(CategoryWriteFailure.NameRepeated)

    @Test
    fun `the list`() = assertWholeList(CategoriesUiState(counted = counted(food, transport)))

    @Test
    fun `the list with nothing in it`() = assertWholeList(CategoriesUiState(counted = counted()))

    @Test
    fun `the list of incomes with nothing in it`() =
        assertWholeList(CategoriesUiState(shownType = CategoryType.Income, counted = counted()))

    @Test
    fun `the list being read`() = assertWholeList(CategoriesUiState())

    @Test
    fun `the list that could not be read`() = assertWholeList(CategoriesUiState(failedRead = FailedRead.Stopped))

    @Test
    fun `the list that could not be read again`() =
        assertWholeList(CategoriesUiState(counted = counted(food), failedRead = FailedRead.Stopped))

    @Test
    fun `the new category with no name`() = assertWholeForm(CategoryFormUi(CategoryUpdate("", "food", "blue")))

    @Test
    fun `the new category with a name`() = assertWholeForm(CategoryFormUi(CategoryUpdate("Mascotas", "pets", "teal")))

    @Test
    fun `the new category with a repeated name`() = assertWholeForm(formOf(food).copy(saving = repeated))

    @Test
    fun `the new category that was not saved`() = assertWholeForm(formOf(food).copy(saving = failed))

    @Test
    fun `the new category being left`() = assertWholeForm(formOf(food), isLeaveAsked = true)

    @Test
    fun `the new category that also saves the largest amount`() {
        assertNoTextIsCut {
            AddCategoryScreen(
                state = AddCategoryUiState(CategoryType.Spend, formOf(food)),
                onIntent = {},
                amountToSave = Money(999_999_999L),
            )
        }
        composeRule.onNodeWithText("Crear y guardar", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the new category being saved`() = assertWholeForm(formOf(food).copy(saving = WriteAttempt().started()))

    @Test
    fun `the new category with a reserved name`() = assertWholeForm(formOf(food).copy(saving = reserved))

    @Test
    fun `the new category with a long name`() = assertWholeForm(formOf(longNamed))

    @Test
    fun `the editor being saved`() =
        assertWholeEditor(editing(form = formOf(food).copy(saving = WriteAttempt().started())))

    @Test
    fun `the question while it deletes`() =
        assertWholeEditor(editing(sheet = EditCategorySheet.Delete(WriteAttempt().started())))

    @Test
    fun `the question about a long name`() =
        assertWholeEditor(editing(form = formOf(longNamed), sheet = EditCategorySheet.Delete()))

    @Test
    fun `a long name in the list`() = assertWholeList(CategoriesUiState(counted = counted(longNamed, food)))

    @Test
    fun `a refused name is brought back into view`() {
        var state: EditCategoryUiState by mutableStateOf(editing())
        render { EditCategoryScreen(state = state, onIntent = {}) }
        composeRule.onNodeWithContentDescription("Mascotas").performScrollTo()
        composeRule.onNodeWithText("Nombre").assertIsNotDisplayed()

        state = editing(form = formOf(food).copy(saving = repeated))
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Nombre").assertIsDisplayed()
    }

    @Test
    fun `the editor`() = assertWholeEditor(editing())

    @Test
    fun `the editor with a change`() =
        assertWholeEditor(editing(form = formOf(food).copy(draft = CategoryDraft(colorId = "red"))))

    @Test
    fun `the editor that did not save`() = assertWholeEditor(editing(form = formOf(food).copy(saving = failed)))

    @Test
    fun `the editor searching an icon that is not there`() =
        assertWholeEditor(editing(form = formOf(food).copy(iconQuery = "dinosaurio")))

    @Test
    fun `the editor being left`() = assertWholeEditor(editing(sheet = EditCategorySheet.LeaveUnsaved))

    @Test
    fun `the question before a delete`() {
        assertWholeEditor(editing(movementCount = 1_204, sheet = EditCategorySheet.Delete()))
        composeRule.onNodeWithText("Cancelar").assertIsDisplayed()
    }

    @Test
    fun `the question with no count`() {
        assertWholeEditor(editing(movementCount = null, sheet = EditCategorySheet.Delete(failed)))
        composeRule.onNodeWithText("Cancelar").assertIsDisplayed()
    }

    @Test
    fun `the question after a delete that failed`() {
        assertWholeEditor(editing(movementCount = 1_204, sheet = EditCategorySheet.Delete(failed)))
        composeRule.onNodeWithText("Cancelar").assertIsDisplayed()
    }

    @Test
    fun `the editor of a category that is gone`() = assertWholeEditor(EditCategoryUiState(EditCategoryPage.Gone))

    @Test
    fun `the editor that could not read`() =
        assertWholeEditor(EditCategoryUiState(EditCategoryPage.Unreadable(isRetrying = false)))

    @Test
    fun `the icons are reached under the colours`() {
        render { EditCategoryScreen(state = editing(), onIntent = {}) }

        composeRule.onNodeWithText("Dibujo").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Guardar cambios").assertIsDisplayed()
        assertEquals(emptyList(), composeRule.brokenTexts(), theme)
    }

    @Test
    fun `what a search did not find is read over the button`() {
        render {
            EditCategoryScreen(state = editing(form = formOf(food).copy(iconQuery = "dinosaurio")), onIntent = {})
        }

        val notFound: DpRect = composeRule.onNodeWithText("No hay dibujos", substring = true).getUnclippedBoundsInRoot()
        val save: DpRect = composeRule.onNodeWithText("Guardar cambios").getUnclippedBoundsInRoot()

        assertTrue(notFound.bottom <= save.top, "$theme: ${notFound.bottom} over ${save.top}")
    }

    @Test
    fun `the button that creates stands off the edge`() {
        render {
            AddCategoryScreen(state = AddCategoryUiState(CategoryType.Spend, formOf(food)), onIntent = {})
        }

        val create: DpRect = composeRule.onNodeWithText("Crear «Comida»").getUnclippedBoundsInRoot()
        val page: DpRect = composeRule.onRoot().getUnclippedBoundsInRoot()

        assertTrue(page.bottom - create.bottom >= 16.dp, "$theme: ${page.bottom - create.bottom}")
    }

    private fun counted(vararg categories: Category): CountedCategories = CountedCategories(
        categories.toList(),
        MovementCounts(byCategory = mapOf(food.categoryId to 1_204), uncategorizedSpends = 12),
    )

    private fun assertWholeList(state: CategoriesUiState): Unit =
        assertNoTextIsCut { CategoriesScreen(state = state, onIntent = {}, onBack = {}) }

    private fun assertWholeForm(form: CategoryFormUi, isLeaveAsked: Boolean = false): Unit = assertNoTextIsCut {
        AddCategoryScreen(state = AddCategoryUiState(CategoryType.Spend, form, isLeaveAsked), onIntent = {})
    }

    private fun assertWholeEditor(state: EditCategoryUiState): Unit =
        assertNoTextIsCut { EditCategoryScreen(state = state, onIntent = {}) }

    private fun assertNoTextIsCut(screen: @Composable () -> Unit) {
        render(screen)
        assertEquals(emptyList(), composeRule.brokenTexts(), theme)
    }

    private fun render(screen: @Composable () -> Unit) {
        composeRule.setContent { EmmTheme(isDark = isDark) { screen() } }
        composeRule.waitForIdle()
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<Array<Any>> = listOf(arrayOf("Oscuro", true), arrayOf("Claro", false))
    }
}

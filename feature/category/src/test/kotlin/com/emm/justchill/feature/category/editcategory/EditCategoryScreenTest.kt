package com.emm.justchill.feature.category.editcategory

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.category.editing
import com.emm.justchill.feature.category.food
import com.emm.justchill.feature.category.form.CategoryDraft
import com.emm.justchill.feature.category.form.CategoryWriteFailure
import com.emm.justchill.feature.category.form.WriteAttempt
import com.emm.justchill.feature.category.formOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class EditCategoryScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<EditCategoryIntent> = mutableListOf()

    @Test
    fun `leaving is confirmed from its question`() {
        render(editing(sheet = EditCategorySheet.LeaveUnsaved))

        composeRule.onNodeWithText("Salir sin guardar").performClick()

        composeRule.waitUntil { intents.isNotEmpty() }
        assertEquals(listOf<EditCategoryIntent>(EditCategoryIntent.LeaveConfirmed), intents)
    }

    @Test
    fun `there is nothing to save until something changes`() {
        render(editing())

        composeRule.onNodeWithText("Guardar cambios").assertIsNotEnabled()
    }

    @Test
    fun `a change can be saved`() {
        render(editing(form = formOf(food).copy(draft = CategoryDraft(colorId = "red"))))

        composeRule.onNodeWithText("Guardar cambios").assertIsEnabled().performClick()

        assertEquals(listOf<EditCategoryIntent>(EditCategoryIntent.SaveClicked("Comida")), intents)
    }

    @Test
    fun `the back of the system is heard only with something to lose`() {
        var state: EditCategoryUiState by mutableStateOf(editing())
        var hasLeft: Boolean by mutableStateOf(false)
        lateinit var back: OnBackPressedDispatcher
        composeRule.setContent {
            back = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            BackHandler { hasLeft = true }
            EmmTheme { EditCategoryScreen(state = state, onIntent = { intents += it }) }
        }

        composeRule.runOnIdle { back.onBackPressed() }
        assertTrue(hasLeft)
        assertEquals(emptyList(), intents)

        state = editing(form = formOf(food).copy(draft = CategoryDraft(colorId = "red")))
        composeRule.runOnIdle { back.onBackPressed() }
        assertEquals(listOf<EditCategoryIntent>(EditCategoryIntent.FormBackClicked("Comida")), intents)
    }

    @Test
    fun `a blank name cannot be saved`() {
        render(editing(form = formOf(food).copy(draft = CategoryDraft(name = " "))))

        composeRule.onNodeWithText("Escribe un nombre").assertIsNotEnabled()
    }

    @Test
    fun `it cannot be deleted while it saves`() {
        render(editing(form = formOf(food).copy(saving = WriteAttempt().started())))

        composeRule.onNodeWithText("Borrar categoría").assertIsNotEnabled()
    }

    @Test
    fun `deleting says how many movements lose their category`() {
        render(deleting(movementCount = 142))

        composeRule.onNodeWithText("¿Borrar «Comida»?").assertIsDisplayed()
        composeRule.onNodeWithText(
            "142 movimientos se quedan sin categoría. Sus montos no cambian. No se puede deshacer.",
        ).assertIsDisplayed()
    }

    @Test
    fun `deleting speaks of one movement in singular`() {
        render(deleting(movementCount = 1))

        composeRule.onNodeWithText(
            "1 movimiento se queda sin categoría. Su monto no cambia. No se puede deshacer.",
        ).assertIsDisplayed()
    }

    @Test
    fun `deleting an unused category says nothing uses it`() {
        render(deleting(movementCount = 0))

        composeRule.onNodeWithText("Ningún movimiento la usa. No se puede deshacer.").assertIsDisplayed()
    }

    @Test
    fun `deleting admits that the movements could not be counted`() {
        render(deleting(movementCount = null))

        composeRule.onNodeWithText(
            "No pudimos contar sus movimientos. Los que tenga se quedan sin categoría y sus montos no cambian. " +
                "No se puede deshacer.",
        ).assertIsDisplayed()
    }

    @Test
    fun `a delete that failed says so in its question`() {
        render(deleting(movementCount = 1, attempt = WriteAttempt().failedWith(CategoryWriteFailure.NotWritten)))

        composeRule.onNodeWithText("No se borró. Prueba otra vez").assertIsDisplayed()
    }

    @Test
    fun `a category that is gone offers the way back`() {
        render(EditCategoryUiState(EditCategoryPage.Gone))

        composeRule.onNodeWithText("Esta categoría ya no está").assertIsDisplayed()
        composeRule.onNodeWithText("Ver mis categorías").performClick()

        assertEquals(listOf<EditCategoryIntent>(EditCategoryIntent.BackClicked), intents)
    }

    private fun deleting(movementCount: Int?, attempt: WriteAttempt = WriteAttempt()): EditCategoryUiState =
        editing(movementCount = movementCount, sheet = EditCategorySheet.Delete(attempt))

    private fun render(state: EditCategoryUiState) {
        composeRule.setContent { EmmTheme { EditCategoryScreen(state = state, onIntent = { intents += it }) } }
    }
}

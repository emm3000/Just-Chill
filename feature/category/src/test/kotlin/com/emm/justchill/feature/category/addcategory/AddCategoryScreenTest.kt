package com.emm.justchill.feature.category.addcategory

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.category.form.CategoryFormChange
import com.emm.justchill.feature.category.form.CategoryFormUi
import com.emm.justchill.feature.category.form.CategoryWriteFailure
import com.emm.justchill.feature.category.form.WriteAttempt
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AddCategoryScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<AddCategoryIntent> = mutableListOf()

    @Test
    fun `leaving is confirmed from its question`() {
        render(name = "Mascotas", isLeaveAsked = true)

        composeRule.onNodeWithText("Salir sin guardar").performClick()

        composeRule.waitUntil { intents.isNotEmpty() }
        assertEquals(listOf<AddCategoryIntent>(AddCategoryIntent.LeaveConfirmed), intents)
    }

    @Test
    fun `it opens on the name and cannot save without one`() {
        render(name = "")

        composeRule.onNodeWithText("ej. Comida").assertIsFocused()
        composeRule.onNodeWithText("Escribe un nombre").assertIsNotEnabled()

        composeRule.onNodeWithText("ej. Comida").performTextInput("Zapatos")
        composeRule.waitForIdle()
        assertEquals(
            listOf<AddCategoryIntent>(AddCategoryIntent.FormChanged(CategoryFormChange.NameTyped("Zapatos"))),
            intents,
        )
    }

    @Test
    fun `an income suggests an income`() {
        render(name = "", type = CategoryType.Income)

        composeRule.onNodeWithText("ej. Sueldo").assertIsDisplayed()
    }

    @Test
    fun `the button names what it creates`() {
        render(name = " Mascotas ")

        composeRule.onNodeWithText("Crear «Mascotas»").performClick()

        assertEquals(listOf<AddCategoryIntent>(AddCategoryIntent.SaveClicked(" Mascotas ")), intents)
    }

    @Test
    fun `the button says the amount it also saves`() {
        render(name = "Mascotas", amountToSave = Money(1_800L))

        composeRule.onNodeWithText("Crear y guardar S/\u00A018.00").performClick()

        assertEquals(listOf<AddCategoryIntent>(AddCategoryIntent.SaveClicked("Mascotas")), intents)
    }

    @Test
    fun `without a name the button promises no save`() {
        render(name = "", amountToSave = Money(1_800L))

        composeRule.onNodeWithText("Escribe un nombre").assertIsNotEnabled()
    }

    @Test
    fun `the done key saves`() {
        render(name = "Mascotas")

        composeRule.onNodeWithText("Mascotas").performImeAction()

        assertEquals(listOf<AddCategoryIntent>(AddCategoryIntent.SaveClicked("Mascotas")), intents)
    }

    @Test
    fun `a repeated name is told under the name`() {
        render(name = "Comida", saving = WriteAttempt().failedWith(CategoryWriteFailure.NameRepeated))

        composeRule.onNodeWithText("Ya tienes una categoría con ese nombre", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("No se guardó. Prueba otra vez").assertDoesNotExist()
    }

    @Test
    fun `a reserved name is told under the name`() {
        render(name = "Sin categoría", saving = WriteAttempt().failedWith(CategoryWriteFailure.NameReserved))

        composeRule.onNodeWithText("es para lo que no tiene una", substring = true, useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun `a write that failed is told over the button`() {
        render(name = "Mascotas", saving = WriteAttempt().failedWith(CategoryWriteFailure.NotWritten))

        composeRule.onNodeWithText("No se guardó. Prueba otra vez").assertIsDisplayed()
    }

    @Test
    fun `leaving with changes is a question`() {
        render(name = "Mascotas", isLeaveAsked = true)

        composeRule.onNodeWithText("¿Salir sin guardar?").assertIsDisplayed()
        composeRule.onNodeWithText("Seguir editando").performClick()

        composeRule.waitUntil { intents.isNotEmpty() }
        assertEquals(listOf<AddCategoryIntent>(AddCategoryIntent.LeaveDismissed), intents)
    }

    private fun render(
        name: String,
        type: CategoryType = CategoryType.Spend,
        saving: WriteAttempt = WriteAttempt(),
        isLeaveAsked: Boolean = false,
        amountToSave: Money? = null,
    ) {
        val state = AddCategoryUiState(
            categoryType = type,
            form = CategoryFormUi(start = CategoryUpdate(name, "food", "blue"), saving = saving),
            isLeaveAsked = isLeaveAsked,
        )
        composeRule.setContent {
            EmmTheme { AddCategoryScreen(state = state, onIntent = { intents += it }, amountToSave = amountToSave) }
        }
    }
}

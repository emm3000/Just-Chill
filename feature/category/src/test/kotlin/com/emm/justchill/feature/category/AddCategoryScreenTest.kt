package com.emm.justchill.feature.category

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AddCategoryScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val colorNames: Map<String, String> = mapOf(
        "red" to "Rojo",
        "orange" to "Naranja",
        "yellow" to "Amarillo",
        "green" to "Verde",
        "teal" to "Turquesa",
        "blue" to "Azul",
        "purple" to "Morado",
        "pink" to "Rosado",
        "brown" to "Marrón",
        "gray" to "Gris",
    )
    private val isRadioOption: SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
    private val intents: MutableList<AddCategoryIntent> = mutableListOf()

    @Test
    fun `the preview stands in for a name until one is written`() {
        render(AddCategoryUiState())

        composeRule.onNodeWithText("Tu categoría").assertIsDisplayed()
    }

    @Test
    fun `only the picked colour is on`() {
        var state: AddCategoryUiState by mutableStateOf(AddCategoryUiState())
        composeRule.setContent { EmmTheme { AddCategoryContent(state = state, onIntent = {}) } }

        colorNames.forEach { (pickedId: String, pickedName: String) ->
            state = AddCategoryUiState(colorId = pickedId)

            composeRule.onNodeWithText(pickedName).assertIsSelected()
            (colorNames.values - pickedName).forEach { other: String ->
                composeRule.onNodeWithText(other).assertIsNotSelected()
            }
        }
    }

    @Test
    fun `every colour is a radio option`() {
        render(AddCategoryUiState())

        colorNames.values.forEach { name: String -> composeRule.onNodeWithText(name).assert(isRadioOption) }
    }

    @Test
    fun `every colour is a 48dp target`() {
        render(AddCategoryUiState())

        colorNames.values.forEach { name: String ->
            composeRule.onNodeWithText(name).assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun `only the picked icon is on`() {
        render(AddCategoryUiState(iconId = "coffee"))

        composeRule.onNodeWithContentDescription("Cafetería").assertIsSelected()
        composeRule.onNodeWithContentDescription("Restaurante").assertIsNotSelected()
    }

    @Test
    fun `an icon is a radio option`() {
        render(AddCategoryUiState())

        composeRule.onNodeWithContentDescription("Cafetería").assert(isRadioOption)
    }

    @Test
    fun `a tap on a colour picks it`() {
        render(AddCategoryUiState())

        composeRule.onNodeWithText("Naranja").performScrollTo().performClick()

        assertEquals(listOf<AddCategoryIntent>(AddCategoryIntent.OnColorChange("orange")), intents)
    }

    @Test
    fun `the type switches in place`() {
        render(AddCategoryUiState())

        composeRule.onNodeWithContentDescription("Tipo: Gasto").assertIsSelected()
        composeRule.onNodeWithContentDescription("Tipo: Ingreso").performClick()

        assertEquals(
            listOf<AddCategoryIntent>(AddCategoryIntent.OnCategoryTypeChange(CategoryType.Income)),
            intents,
        )
    }

    @Test
    fun `a form opened to capture a movement keeps its type`() {
        render(AddCategoryUiState(), isTypeFixed = true)

        composeRule.onNodeWithText("Nombre").assertExists()
        composeRule.onNodeWithContentDescription("Tipo: Ingreso").assertDoesNotExist()
    }

    @Test
    fun `the done key of the keyboard saves a named category`() {
        render(AddCategoryUiState(name = "Regalos", isAllFieldValidated = true))

        composeRule.onNode(
            hasSetTextAction() and SemanticsMatcher("holds Regalos") { node ->
                node.config[SemanticsProperties.EditableText].text == "Regalos"
            },
        ).performImeAction()

        assertEquals(listOf<AddCategoryIntent>(AddCategoryIntent.OnSave), intents)
    }

    private fun render(state: AddCategoryUiState, isTypeFixed: Boolean = false) {
        composeRule.setContent {
            EmmTheme {
                AddCategoryContent(
                    state = state,
                    isTypeFixed = isTypeFixed,
                    onIntent = { intent: AddCategoryIntent -> intents += intent },
                )
            }
        }
    }
}

package com.emm.justchill.feature.category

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

    private val intents: MutableList<AddCategoryIntent> = mutableListOf()

    @Test
    fun `the preview stands in for a name until one is written`() {
        render(AddCategoryUiState())

        composeRule.onNodeWithText("Tu categoría").assertIsDisplayed()
    }

    @Test
    fun `every colour is a 48dp option that says its name and whether it is on`() {
        render(AddCategoryUiState(colorId = "red"))

        listOf("Pizarra", "Salvia", "Malva", "Ocre", "Grafito").forEach { name: String ->
            composeRule.onNodeWithText(name).assertIsNotSelected()
        }
        composeRule.onNodeWithText("Terracota")
            .assertIsSelected()
            .assertHeightIsAtLeast(48.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
    }

    @Test
    fun `a tap on a colour picks it`() {
        render(AddCategoryUiState())

        composeRule.onNodeWithText("Ocre").performScrollTo().performClick()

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
    fun `the done key of the keyboard saves a named category`() {
        render(AddCategoryUiState(name = "Regalos", isAllFieldValidated = true))

        composeRule.onNode(
            hasSetTextAction() and SemanticsMatcher("holds Regalos") { node ->
                node.config[SemanticsProperties.EditableText].text == "Regalos"
            },
        ).performImeAction()

        assertEquals(listOf<AddCategoryIntent>(AddCategoryIntent.OnSave), intents)
    }

    private fun render(state: AddCategoryUiState) {
        composeRule.setContent {
            EmmTheme {
                AddCategoryContent(
                    state = state,
                    onIntent = { intent: AddCategoryIntent -> intents += intent },
                )
            }
        }
    }
}

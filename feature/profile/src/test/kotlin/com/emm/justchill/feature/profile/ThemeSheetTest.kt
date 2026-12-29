package com.emm.justchill.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = SMALL_PHONE)
class ThemeSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val names: Map<ThemeChoice, String> = mapOf(
        ThemeChoice.Dark to "Oscuro",
        ThemeChoice.Light to "Claro",
        ThemeChoice.Phone to "Como el teléfono",
    )
    private var state: ProfileUiState by mutableStateOf(ProfileUiState())
    private var picked: List<ThemeChoice> = emptyList()

    @Test
    fun `the row of Ajustes says the current choice`() {
        render()

        for ([choice: ThemeChoice, name: String] in names) {
            state = ProfileUiState(theme = choice)

            composeRule.onNode(hasText("Tema") and hasClickAction()).assert(hasText(name))
        }
    }

    @Test
    fun `each option picks its own theme`() {
        render()
        state = ProfileUiState(dialog = ProfileDialog.Theme)

        for (name: String in names.values) option(name).performClick()

        assertEquals(names.keys.toList(), picked)
    }

    @Test
    fun `TalkBack hears which of the three is chosen`() {
        render()

        for (chosen: ThemeChoice in names.keys) {
            state = ProfileUiState(theme = chosen, dialog = ProfileDialog.Theme)

            option(names.getValue(chosen)).assertIsSelected()
            for (other: ThemeChoice in names.keys - chosen) option(names.getValue(other)).assertIsNotSelected()
        }
        option("Claro").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
    }

    @Test
    fun `the three are in sight on a small phone with large letters`() {
        render()
        state = ProfileUiState(dialog = ProfileDialog.Theme)

        for (name: String in names.values) option(name).assertIsDisplayed()
        composeRule.onNodeWithText("Cambia cuando cambia tu teléfono").assertIsDisplayed()
    }

    private fun option(name: String) =
        composeRule.onNode(hasText(name) and hasClickAction() and hasAnyAncestor(isDialog()))

    private fun render() {
        RuntimeEnvironment.setFontScale(LARGE_FONT_SCALE)
        composeRule.setContent {
            EmmTheme {
                ProfileScreen(state = state, onThemeChoose = { choice: ThemeChoice -> picked += choice })
            }
        }
    }
}

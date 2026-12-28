package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

private const val HINT: String = "Buscar"
private const val CLEAR: String = "Borrar búsqueda"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class EmmSearchFieldTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var query: String by mutableStateOf("")
    private var changes: Int = 0

    @Test
    fun `the hint leaves with the first letter`() {
        render()
        composeRule.onNodeWithText(HINT, useUnmergedTree = true).assertExists()

        field().performTextInput("t")

        composeRule.onNodeWithText(HINT, useUnmergedTree = true).assertDoesNotExist()
        assertEquals("t", query)
    }

    @Test
    fun `an empty field has nothing to clear`() {
        query = "taxi"
        render()
        composeRule.onNodeWithContentDescription(CLEAR).assertExists()

        query = ""

        composeRule.onNodeWithContentDescription(CLEAR).assertDoesNotExist()
    }

    @Test
    fun `clearing empties the field`() {
        query = "taxi"
        render()

        composeRule.onNodeWithContentDescription(CLEAR).performClick()

        assertEquals("", query)
    }

    @Test
    fun `clearing keeps the keyboard`() {
        query = "taxi"
        render()
        field().performClick()

        composeRule.onNodeWithContentDescription(CLEAR).performClick()

        field().assertIsFocused()
    }

    @Test
    fun `the search key takes the keyboard away`() {
        render()
        field().performClick()
        field().assertIsFocused()

        field().performImeAction()

        field().assertIsNotFocused()
    }

    @Test
    fun `the clear button is big enough to touch`() {
        query = "taxi"
        render()

        composeRule.onNodeWithContentDescription(CLEAR).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `the whole height of the field takes a touch`() {
        render()

        field().assertHeightIsAtLeast(52.dp)
    }

    @Test
    @Config(fontScale = 2f)
    fun `the hint is whole at the largest font`() {
        render()

        assertFalse(composeRule.onNodeWithText(HINT, useUnmergedTree = true).isTextCut())
    }

    @Test
    fun `after a recreation typing goes on at the end of the search`() {
        val activity = StateRestorationTester(composeRule)
        activity.setContent { SearchUnderTest() }
        field().performTextInput("pan")

        activity.emulateSavedInstanceStateRestore()
        field().performTextInput("es")

        assertEquals("panes", query)
    }

    @Test
    fun `a letter typed in the middle leaves the cursor after it`() {
        render()
        field().performTextInput("pn")
        field().performTextInputSelection(TextRange(1))

        field().performTextInput("a")

        assertEquals("pan", query)
        assertEquals(TextRange(2), field().fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
    }

    @Test
    fun `moving the cursor does not ask for the same search again`() {
        render()
        field().performTextInput("pan")
        val before: Int = changes

        field().performTextInputSelection(TextRange(1))

        assertEquals(before, changes)
    }

    @Test
    fun `typing after a clear starts another search`() {
        render()
        field().performTextInput("pan")
        composeRule.onNodeWithContentDescription(CLEAR).performClick()

        field().performTextInput("té")

        assertEquals("té", query)
    }

    private fun field(): SemanticsNodeInteraction = composeRule.onNode(hasSetTextAction())

    private fun render() {
        composeRule.setContent { SearchUnderTest() }
        composeRule.waitForIdle()
    }

    @Composable
    private fun SearchUnderTest() {
        EmmTheme {
            EmmSearchField(
                query = query,
                onQueryChange = { typed: String ->
                    changes++
                    query = typed
                },
                hint = HINT,
            )
        }
    }
}

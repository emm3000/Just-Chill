package com.emm.justchill.core.ui.atoms

import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.AccessibilityAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextClearance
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
import kotlin.test.assertNotNull

private const val HINT: String = "Buscar"
private const val CLEAR: String = "Borrar búsqueda"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class EmmSearchFieldTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var query: String by mutableStateOf("")
    private val told: MutableList<String> = mutableListOf()

    @Test
    fun `the hint leaves with the first letter`() {
        render()
        composeRule.onNodeWithText(HINT, useUnmergedTree = true).assertExists()

        field().performTextInput("t")

        composeRule.onNodeWithText(HINT, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `an empty field has nothing to clear`() {
        render()
        type("t")
        composeRule.onNodeWithContentDescription(CLEAR).assertExists()

        field().performTextClearance()

        composeRule.onNodeWithContentDescription(CLEAR).assertDoesNotExist()
    }

    @Test
    fun `clearing empties the field`() {
        query = "taxi"
        render()

        composeRule.onNodeWithContentDescription(CLEAR).performClick()

        assertEquals("", shown())
    }

    @Test
    fun `a cleared search is told`() {
        query = "taxi"
        render()

        composeRule.onNodeWithContentDescription(CLEAR).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(""), told)
    }

    @Test
    fun `clearing does not take the focus`() {
        query = "taxi"
        render()

        composeRule.onNodeWithContentDescription(CLEAR).performClick()

        field().assertIsNotFocused()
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
        type("pan")

        activity.emulateSavedInstanceStateRestore()
        type("es")

        assertEquals("panes", shown())
    }

    @Test
    fun `a letter typed in the middle leaves the cursor after it`() {
        render()
        type("pn")
        field().performTextInputSelection(TextRange(1))

        type("a")

        assertEquals("pan", shown())
        assertEquals(TextRange(2), field().fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
    }

    @Test
    fun `moving the cursor does not ask for the same search again`() {
        render()
        type("pan")

        field().performTextInputSelection(TextRange(1))
        composeRule.waitForIdle()

        assertEquals(listOf("pan"), told)
    }

    @Test
    fun `moving the cursor does not draw again what reads the search`() {
        var draws = 0
        composeRule.setContent {
            EmmTheme {
                val typed: TypedText = rememberTypedText(recordId = "search", startingText = "pan", onTextChange = {})
                if (typed.text.isNotEmpty()) SideEffect { draws++ }
                EmmSearchField(typed = typed, hint = HINT)
            }
        }
        composeRule.waitForIdle()
        val before: Int = draws

        listOf(1, 2).forEach { place: Int ->
            field().performTextInputSelection(TextRange(place))
            composeRule.waitForIdle()
        }

        assertEquals(before, draws)
    }

    @Test
    fun `typing after a clear starts another search`() {
        render()
        type("pan")
        composeRule.onNodeWithContentDescription(CLEAR).performClick()

        type("té")

        assertEquals("té", shown())
    }

    @Test
    fun `TalkBack hears what the field searches`() {
        render()

        composeRule.onNode(hasSetTextAction() and hasContentDescription(HINT)).assertExists()
    }

    @Test
    fun `a letter still being composed takes its accent`() {
        render()
        val keyboard: InputConnection = openKeyboard()

        composeRule.runOnUiThread { keyboard.setComposingText("n", 1) }
        composeRule.waitForIdle()
        composeRule.runOnUiThread { keyboard.commitText("ñ", 1) }
        composeRule.waitForIdle()

        assertEquals("ñ", shown())
        assertEquals(listOf("n", "ñ"), told)
    }

    @Test
    fun `a search that was cut is pasted back`() {
        render()
        type("pan")
        field().performTextInputSelection(TextRange(0, 3))

        run(SemanticsActions.CutText)
        assertEquals("", shown())
        run(SemanticsActions.PasteText)

        assertEquals("pan", shown())
    }

    @Test
    fun `a search kept by nobody else comes back after a recreation`() {
        val activity = StateRestorationTester(composeRule)
        activity.setContent { EmmTheme { EmmSearchField(typed = rememberSearchText(), hint = HINT) } }
        type("pan")

        activity.emulateSavedInstanceStateRestore()

        assertEquals("pan", shown())
    }

    private fun run(key: SemanticsPropertyKey<AccessibilityAction<() -> Boolean>>) {
        val action: () -> Boolean = assertNotNull(field().fetchSemanticsNode().config[key].action)
        composeRule.runOnUiThread { check(action()) }
        composeRule.waitForIdle()
    }

    private fun openKeyboard(): InputConnection {
        field().performClick()
        val view: View = (field().fetchSemanticsNode().root as ViewRootForTest).view
        return assertNotNull(composeRule.runOnUiThread { view.onCreateInputConnection(EditorInfo()) })
    }

    private fun type(text: String) {
        field().performTextInput(text)
        composeRule.waitForIdle()
    }

    private fun shown(): String = field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    private fun field(): SemanticsNodeInteraction = composeRule.onNode(hasSetTextAction())

    private fun render() {
        composeRule.setContent { SearchUnderTest() }
        composeRule.waitForIdle()
    }

    @Composable
    private fun SearchUnderTest() {
        EmmTheme {
            EmmSearchField(
                typed = rememberTypedText(
                    recordId = "search",
                    startingText = query,
                    onTextChange = { text: String ->
                        told += text
                        query = text
                    },
                ),
                hint = HINT,
            )
        }
    }
}

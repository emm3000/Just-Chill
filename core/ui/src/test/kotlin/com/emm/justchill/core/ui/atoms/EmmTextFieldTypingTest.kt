package com.emm.justchill.core.ui.atoms

import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.insert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import kotlin.test.assertTrue

private const val LIMIT: Int = 5
private const val LONGER_THAN_A_DOUBLE_TAP_MS: Long = 1_000
private const val CLOSE: String = "close"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class EmmTextFieldTypingTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val told: MutableList<String> = mutableListOf()
    private val heard: MutableList<String> = mutableListOf()
    private val refused: MutableList<String> = mutableListOf()
    private var kept: String by mutableStateOf("")
    private var rewriteCount: Int by mutableIntStateOf(0)
    private var recordId: String by mutableStateOf("yape")

    @Test
    fun `the field starts with the text it is given`() {
        kept = "Yape"
        render()

        assertEquals("Yape", shown())
    }

    @Test
    fun `the text it starts with is not told as typed`() {
        kept = "Yape"
        render()

        assertEquals(emptyList(), told)
    }

    @Test
    fun `what is typed is told`() {
        render()

        type("BCP")

        assertEquals(listOf("BCP"), told)
    }

    @Test
    fun `a copy that comes back late leaves the text as it was typed`() {
        render()
        type("Yap")
        type("e")

        kept = "Yap"

        assertEquals("Yape", shown())
    }

    @Test
    fun `the cursor stays where the text was changed`() {
        kept = "Cja"
        render(onTold = { text: String -> kept = text })
        field().performTextInputSelection(TextRange(1))

        type("a")

        assertEquals("Caja", kept)
        assertEquals(TextRange(2), cursor())
    }

    @Test
    fun `a letter still being composed takes its tilde`() {
        render(onTold = { text: String -> kept = text })
        val keyboard: InputConnection = openKeyboard()

        composeRule.runOnUiThread { keyboard.setComposingText("n", 1) }
        composeRule.waitForIdle()
        composeRule.runOnUiThread { keyboard.setComposingText("ñ", 1) }
        composeRule.waitForIdle()
        composeRule.runOnUiThread { keyboard.commitText("ñandú", 1) }
        composeRule.waitForIdle()

        assertEquals("ñandú", shown())
        assertEquals(listOf("n", "ñ", "ñandú"), told)
    }

    @Test
    fun `an accent left half composed becomes its letter`() {
        kept = "Caf"
        render(onTold = { text: String -> kept = text })
        val keyboard: InputConnection = openKeyboard()

        composeRule.runOnUiThread { keyboard.setComposingText("´", 1) }
        composeRule.waitForIdle()
        composeRule.runOnUiThread { keyboard.commitText("é", 1) }
        composeRule.waitForIdle()

        assertEquals("Café", kept)
        assertEquals("Café", shown())
    }

    @Test
    fun `a refused text does not reach the field`() {
        kept = "Yape"
        render(canChange = ::fits)

        type(" de Ana")

        assertEquals("Yape", shown())
    }

    @Test
    fun `a refused text is told as refused`() {
        kept = "Yape"
        render(canChange = ::fits)

        type(" de Ana")

        assertEquals(listOf("Yape de Ana"), refused)
    }

    @Test
    fun `a refused text is never told as typed`() {
        kept = "Yape"
        render(canChange = ::fits)

        type(" de Ana")

        assertEquals("Yape", shown())
        assertEquals(emptyList(), told)
    }

    @Test
    fun `what was accepted is told before what was refused after it`() {
        render(canChange = ::fits)
        val keyboard: InputConnection = openKeyboard()

        composeRule.runOnUiThread {
            keyboard.commitText("Yape", 1)
            keyboard.commitText(" de Ana", 1)
        }
        composeRule.waitForIdle()

        assertEquals(listOf("typed Yape", "refused Yape de Ana"), heard)
    }

    @Test
    fun `the selection comes back after a recreation`() {
        val restoration: StateRestorationTester = StateRestorationTester(composeRule)
        render(restoration = restoration, onTold = { text: String -> kept = text })
        type("Yape")
        field().performTextInputSelection(TextRange(1, 3))

        restoration.emulateSavedInstanceStateRestore()

        assertEquals("Yape", shown())
        assertEquals(TextRange(1, 3), cursor())
    }

    @Test
    fun `the selection of one record is not left on another after a recreation`() {
        val restoration: StateRestorationTester = StateRestorationTester(composeRule)
        kept = "Yape"
        render(restoration = restoration)
        field().performTextInputSelection(TextRange(1))

        recordId = "cash"
        restoration.emulateSavedInstanceStateRestore()

        assertEquals(TextRange(4), cursor())
    }

    @Test
    fun `another record starts with its own text`() {
        kept = "Yape"
        render()
        type(" de Ana")

        recordId = "cash"
        kept = "Efectivo"

        assertEquals("Efectivo", shown())
    }

    @Test
    fun `what was typed dies with the process when nobody kept it`() {
        val restoration: StateRestorationTester = StateRestorationTester(composeRule)
        render(restoration = restoration)
        type("Yape")

        restoration.emulateSavedInstanceStateRestore()

        assertEquals("", shown())
        assertEquals(TextRange.Zero, cursor())
    }

    @Test
    fun `what is typed is in no saved state`() {
        val registry: SaveableStateRegistry = SaveableStateRegistry(restoredValues = null, canBeSaved = { true })
        render(registry = registry)
        type("secreto")
        field().performTextReplacement("otro secreto")

        val saved: String = composeRule.runOnUiThread { registry.performSave() }.values.flatten().joinToString()

        assertFalse("secreto" in saved, "the text is in $saved")
        assertTrue("[yape, 12, 12]" in saved, "the selection is not in $saved")
    }

    @Test
    fun `the action of the keyboard runs what the field was given`() {
        var doneCount: Int = 0
        render(onKeyboardAction = { doneCount++ })
        type("Yape")

        field().performImeAction()

        composeRule.runOnIdle { assertEquals(1, doneCount) }
    }

    @Test
    fun `what is drawn around the text is not told as typed`() {
        render(outputTransformation = { insert(0, "S/") })

        type("10")

        assertEquals("S/10", shown())
        assertEquals(listOf("10"), told)
    }

    @Test
    fun `a tap never leaves the cursor inside what is drawn before the text`() {
        render(outputTransformation = { insert(0, "S/ ") })
        type("10")

        val reached: Set<TextRange> = (0..60 step 4).map { x: Int -> cursorAfterATapAt(x.dp) }.toSet()

        assertEquals(setOf(TextRange(0), TextRange(3), TextRange(4), TextRange(5)), reached)
    }

    @Test
    fun `what is only drawn is dropped from a text that brings it`() {
        render(drawnText = "S/ ", canChange = ::fits)

        type("S/ 1000")

        assertEquals("1000", shown())
        assertEquals(listOf("1000"), told)
        assertEquals(emptyList(), refused)
    }

    @Test
    fun `what ends the field is drawn and can be tapped`() {
        var closeCount: Int = 0
        render(
            trailing = {
                Box(modifier = Modifier.testTag(CLOSE).size(48.dp).clickable { closeCount++ })
            },
        )

        composeRule.onNodeWithTag(CLOSE).performClick()

        composeRule.runOnIdle { assertEquals(1, closeCount) }
    }

    @Test
    fun `a text rewritten under the field is taken with the cursor at its end`() {
        kept = "Yape"
        render()
        field().performTextInputSelection(TextRange(1))

        rewriteTo("Yape de Ana")

        assertEquals("Yape de Ana", shown())
        assertEquals(TextRange("Yape de Ana".length), cursor())
    }

    @Test
    fun `a text rewritten in the frame of a letter is the last one told`() {
        kept = "Yape"
        render()
        val insert: (AnnotatedString) -> Boolean =
            assertNotNull(field().fetchSemanticsNode().config[SemanticsActions.InsertTextAtCursor].action)

        composeRule.runOnUiThread {
            assertTrue(insert(AnnotatedString("s")))
            kept = "Yape de Ana"
            rewriteCount++
        }
        composeRule.waitForIdle()

        assertEquals("Yape de Ana", shown())
        assertEquals("Yape de Ana", told.last())
    }

    private fun cursorAfterATapAt(x: Dp): TextRange {
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_DOUBLE_TAP_MS)
        field().performTouchInput { click(Offset(x = (20.dp + x).toPx(), y = bottom - 28.dp.toPx())) }
        composeRule.waitForIdle()
        return cursor()
    }

    private fun rewriteTo(text: String) {
        kept = text
        rewriteCount++
        composeRule.waitForIdle()
    }

    private fun fits(from: String, to: String): Boolean = to.length <= LIMIT || to.length <= from.length

    private fun type(text: String) {
        field().performTextInput(text)
        composeRule.waitForIdle()
    }

    private fun field(): SemanticsNodeInteraction = composeRule.onNode(hasSetTextAction())

    private fun shown(): String = field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    private fun cursor(): TextRange = field().fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]

    private fun openKeyboard(): InputConnection {
        field().performClick()
        field().assertIsFocused()
        val view: View = (field().fetchSemanticsNode().root as ViewRootForTest).view
        return assertNotNull(composeRule.runOnUiThread { view.onCreateInputConnection(EditorInfo()) })
    }

    private fun render(
        restoration: StateRestorationTester? = null,
        registry: SaveableStateRegistry? = null,
        canChange: (from: String, to: String) -> Boolean = { _, _ -> true },
        onKeyboardAction: KeyboardActionHandler? = null,
        outputTransformation: OutputTransformation? = null,
        drawnText: String = "",
        trailing: (@Composable () -> Unit)? = null,
        onTold: (String) -> Unit = {},
    ) {
        val content: @Composable () -> Unit = {
            val registryInUse: SaveableStateRegistry? = registry ?: LocalSaveableStateRegistry.current
            CompositionLocalProvider(LocalSaveableStateRegistry provides registryInUse) {
                EmmTheme {
                    EmmTextField(
                        label = "Nombre",
                        typed = rememberTypedText(
                            recordId = recordId,
                            startingText = kept,
                            onTextChange = { text: String ->
                                told += text
                                heard += "typed $text"
                                onTold(text)
                            },
                            canChange = canChange,
                            rewriteCount = rewriteCount,
                            drawnText = drawnText,
                            onRefuse = { text: String ->
                                refused += text
                                heard += "refused $text"
                            },
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        onKeyboardAction = onKeyboardAction,
                        outputTransformation = outputTransformation,
                        trailing = trailing,
                    )
                }
            }
        }
        if (restoration == null) composeRule.setContent(content) else restoration.setContent(content)
        composeRule.waitForIdle()
    }
}

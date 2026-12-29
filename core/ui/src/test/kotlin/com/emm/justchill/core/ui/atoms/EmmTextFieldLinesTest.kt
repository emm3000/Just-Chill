package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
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
import kotlin.test.assertTrue

private const val REASON: String = "Escribe un mensaje"

private val sixLines: String = List(6) { "Una línea" }.joinToString("\n")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class EmmTextFieldLinesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var keyboardActions: Int = 0

    @Test
    fun `a field of several lines grows with its text`() {
        render(text = sixLines, isMultiline = true)

        assertTrue(fieldHeight() > 160.dp, "it is ${fieldHeight()} tall")
        assertFalse(field().isTextCut())
    }

    @Test
    fun `a field of several lines leaves its reason the room it needs`() {
        render(text = sixLines, isMultiline = true, error = REASON, modifier = Modifier.heightIn(max = 160.dp))

        val reason: SemanticsNodeInteraction = composeRule.onNodeWithText(REASON, useUnmergedTree = true)
        reason.assertIsDisplayed()
        val reasonEnd: Dp = reason.getUnclippedBoundsInRoot().bottom
        assertTrue(reasonEnd - field().getUnclippedBoundsInRoot().top <= 160.dp)
    }

    @Test
    fun `a field of one line stays as tall whatever it holds`() {
        render(text = sixLines)

        assertTrue(fieldHeight() < 100.dp, "it is ${fieldHeight()} tall")
    }

    @Test
    fun `enter makes a new line in a field of several lines`() {
        render(text = "Hola", isMultiline = true)

        pressEnter()

        assertEquals("Hola\n", shown())
    }

    @Test
    fun `enter acts in a field of one line`() {
        render(text = "Hola")

        pressEnter()

        assertEquals("Hola" to 1, shown() to keyboardActions)
    }

    private fun pressEnter() {
        field().performClick()
        field().performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
    }

    private fun fieldHeight(): Dp {
        val bounds: DpRect = field().getUnclippedBoundsInRoot()
        return bounds.bottom - bounds.top
    }

    private fun field(): SemanticsNodeInteraction = composeRule.onNode(hasSetTextAction())

    private fun shown(): String = field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    private fun render(
        text: String,
        modifier: Modifier = Modifier,
        isMultiline: Boolean = false,
        error: String? = null,
    ) {
        composeRule.setContent {
            EmmTheme {
                EmmTextField(
                    label = "Mensaje",
                    typed = rememberTypedText(recordId = "", startingText = text, onTextChange = {}),
                    error = error,
                    isMultiline = isMultiline,
                    keyboardOptions = KeyboardOptions(
                        imeAction = if (isMultiline) ImeAction.Default else ImeAction.Done,
                    ),
                    onKeyboardAction = { keyboardActions++ },
                    modifier = modifier,
                )
            }
        }
        composeRule.waitForIdle()
    }
}

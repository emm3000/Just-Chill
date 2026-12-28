package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.colorsDownTheMiddle
import com.emm.justchill.core.ui.hasPixelOf
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val NAME: String = "Nombre"
private const val EXAMPLE: String = "Caja Arequipa"
private const val MISMATCH: String = "El correo o la contraseña no coinciden"
private const val TOGGLE: String = "toggle"
private const val ONE_ACCESSIBILITY_PASS_MS: Long = 100
private const val LONG_ENOUGH_TO_BE_TOLD_MS: Long = 1_000

private val severalLines: String = List(6) { "Una línea" }.joinToString("\n")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class EmmTextFieldTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var value: String by mutableStateOf("")
    private var error: String? by mutableStateOf(null)
    private var failureCount: Int by mutableIntStateOf(0)

    @Test
    fun `the outline is borderFocus in both themes`() {
        render()

        assertOutline(EmmColors::borderFocus)
    }

    @Test
    fun `the outline of a field being typed in is accentInk in both themes`() {
        render()

        field().performClick()

        assertOutline(EmmColors::accentInk)
    }

    @Test
    fun `an error turns the outline danger in both themes`() {
        error = MISMATCH
        render()

        assertOutline(EmmColors::danger)
    }

    @Test
    fun `an error keeps the outline danger while the field is typed in`() {
        error = MISMATCH
        render()

        field().performClick()

        assertOutline(EmmColors::danger)
    }

    @Test
    fun `the box of a field is 56dp tall`() {
        render()

        assertEquals(56f, (outlineBottom() - outlineTop()).value, absoluteTolerance = 0.7f)
    }

    @Test
    fun `the name stands above the outline`() {
        render()

        assertTrue(visible(NAME).getUnclippedBoundsInRoot().bottom <= outlineTop())
    }

    @Test
    fun `the reason stands under the outline`() {
        error = MISMATCH
        render()

        assertTrue(visible(MISMATCH).getUnclippedBoundsInRoot().top >= outlineBottom())
        assertTrue(visible(MISMATCH).hasPixelOf(colors.danger))
    }

    @Test
    fun `the example leaves when something is typed`() {
        render()
        visible(EXAMPLE).assertExists()

        field().performTextInput("BCP")

        visible(EXAMPLE).assertDoesNotExist()
        field().assertTextContains("BCP")
    }

    @Test
    fun `a filled field still says its name`() {
        value = "BCP"
        render()

        field().assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(NAME)))
    }

    @Test
    fun `an error is told by the field`() {
        render()
        field().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))

        error = MISMATCH

        field().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, MISMATCH))
    }

    @Test
    fun `a second failure in the same words is told again`() {
        error = MISMATCH
        failureCount = 1
        render()

        failureCount = 2
        composeRule.mainClock.advanceTimeBy(ONE_ACCESSIBILITY_PASS_MS)
        field().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        composeRule.mainClock.advanceTimeBy(LONG_ENOUGH_TO_BE_TOLD_MS)

        field().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, MISMATCH))
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a long reason is whole at font scale 1_3`() {
        error = MISMATCH
        render()

        assertFalse(visible(MISMATCH).isTextCut() || visible(MISMATCH).isWordBroken())
        field().assertHeightIsAtLeast(100.dp)
    }

    @Test
    fun `what ends the field keeps its 48dp inside the outline`() {
        render(trailing = { Box(modifier = Modifier.testTag(TOGGLE).size(48.dp)) })

        val toggleTop: Dp = composeRule.onNodeWithTag(TOGGLE, useUnmergedTree = true).getUnclippedBoundsInRoot().top
        assertEquals(4f, (toggleTop - outlineTop()).value, absoluteTolerance = 0.7f)
        assertEquals(56f, (outlineBottom() - outlineTop()).value, absoluteTolerance = 0.7f)
    }

    @Test
    fun `a field of several lines grows with its text`() {
        value = severalLines
        render(isMultiline = true)

        assertTrue(outlineBottom() - outlineTop() > 56.dp)
        assertFalse(field().isTextCut())
    }

    @Test
    fun `a field of several lines leaves its reason the room it needs`() {
        value = severalLines
        error = MISMATCH
        render(isMultiline = true, modifier = Modifier.heightIn(max = 160.dp))

        visible(MISMATCH).assertIsDisplayed()
        val reasonEnd: Dp = visible(MISMATCH).getUnclippedBoundsInRoot().bottom
        assertTrue(reasonEnd - field().getUnclippedBoundsInRoot().top <= 160.dp)
    }

    @Test
    fun `a hidden password is not written`() {
        value = "secreto"
        render(visualTransformation = PasswordVisualTransformation())

        val written: String = field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertEquals("•••••••", written)
    }

    private fun assertOutline(color: (EmmColors) -> Color) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            val top: Dp = outlineTop() - field().getUnclippedBoundsInRoot().top
            assertEquals(color(colors), field().colorAt(x = 160.dp, y = top + 1.dp), "dark is $dark")
        }
    }

    private fun outlineTop(): Dp = outlineRows().first()

    private fun outlineBottom(): Dp {
        val rows: List<Dp> = outlineRows()
        val inside: Int = rows.zipWithNext().indexOfFirst { (row: Dp, next: Dp) -> next - row > 1.dp }
        val bottomEdge: Dp = rows[inside + 1]
        return rows.last { row: Dp -> row - bottomEdge < 2.dp } + 0.33.dp
    }

    private fun outlineRows(): List<Dp> {
        val top: Dp = field().getUnclippedBoundsInRoot().top
        val outlines: Set<Color> = setOf(colors.borderFocus, colors.accentInk, colors.danger)
        return field().colorsDownTheMiddle()
            .mapIndexedNotNull { row: Int, color: Color -> if (color in outlines) top + (row / 3f).dp else null }
    }

    private fun field(): SemanticsNodeInteraction = composeRule.onNode(hasSetTextAction())

    private fun visible(text: String): SemanticsNodeInteraction =
        composeRule.onNodeWithText(text, useUnmergedTree = true)

    private fun render(
        modifier: Modifier = Modifier,
        isMultiline: Boolean = false,
        visualTransformation: VisualTransformation = VisualTransformation.None,
        trailing: (@Composable () -> Unit)? = null,
    ) {
        composeRule.setContent {
            ControlOnGround(isDark = isDark) {
                colors = LocalEmmColors.current
                EmmTextField(
                    label = NAME,
                    value = value,
                    onValueChange = { value = it },
                    placeholder = EXAMPLE,
                    error = error,
                    failureCount = failureCount,
                    isMultiline = isMultiline,
                    modifier = modifier,
                    visualTransformation = visualTransformation,
                    trailing = trailing,
                )
            }
        }
        composeRule.waitForIdle()
    }
}

package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.KeyboardMode
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.cornersOfItsLines
import com.emm.justchill.core.ui.hasPixelOf
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
import com.emm.justchill.core.ui.textLayout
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

private const val SAVED: String = "Guardaste S/ 18.00 en Comida"
private const val SHORT: String = "Borraste el pago"
private const val LONG: String = "Guardaste S/ 1,234,567.50 en Reparaciones del hogar"
private const val WIDE: String = "Guardaste S/\u00A01,250.50 en Reparaciones del hogar"
private const val UNDO: String = "Deshacer"
private const val NOTICE: String = "notice"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class NoticeTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var undone: Int = 0

    @Test
    fun `a notice sits on the textPrimary ground in both themes`() {
        render()

        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            assertEquals(colors.textPrimary, notice().colorAt(12.dp, 28.dp), "dark is $dark")
            assertTrue(text(SAVED).hasPixelOf(colors.bg), "dark is $dark")
        }
    }

    @Test
    fun `a notice of one line is 56dp tall with its action`() {
        render(message = SHORT)

        notice().assertHeightIsEqualTo(56.dp)
    }

    @Test
    fun `a notice of one line is 56dp tall without an action`() {
        render(message = SHORT, hasAction = false)

        notice().assertHeightIsEqualTo(56.dp)
        composeRule.onNode(hasClickAction()).assertDoesNotExist()
        text(SHORT).assertExists()
    }

    @Test
    fun `the action is 48dp to press`() {
        render()

        action().assertHeightIsAtLeast(48.dp)
        action().assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun `pressing the action runs it`() {
        render()

        action().performClick()

        assertEquals(1, undone)
    }

    @Test
    fun `the action says that it is a button`() {
        render()

        action().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    @Test
    fun `the action is underlined because it has the ground of the notice`() {
        render()

        assertEquals(TextDecoration.Underline, text(UNDO).textLayout().layoutInput.style.textDecoration)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a long message is whole beside its action at font scale 1_3`() {
        render(message = LONG)

        assertFalse(text(LONG).isTextCut() || text(LONG).isWordBroken())
        assertEquals(1, text(UNDO).textLayout().lineCount)
        assertFalse(text(UNDO).isTextCut())
        assertTrue(text(LONG).getUnclippedBoundsInRoot().right <= action().getUnclippedBoundsInRoot().left)
    }

    @Test
    fun `focus from a keyboard draws a ring around the action`() {
        render()
        val middle: Dp = (action().getUnclippedBoundsInRoot().left + action().getUnclippedBoundsInRoot().right) / 2
        val inTheNotice: Dp = middle - notice().getUnclippedBoundsInRoot().left
        assertEquals(colors.textPrimary, notice().colorAt(inTheNotice, 1.dp))

        action().performSemanticsAction(SemanticsActions.RequestFocus)
        action().assertIsFocused()

        assertEquals(colors.bg, notice().colorAt(inTheNotice, 1.dp))
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a message of several lines stays inside the ground at font scale 1_3`() {
        assertInsideTheGround()
        assertTrue(text(WIDE).getUnclippedBoundsInRoot().right <= action().getUnclippedBoundsInRoot().left)
    }

    @Test
    @Config(fontScale = 2f)
    fun `a message of several lines stays inside the ground at the largest font`() {
        assertInsideTheGround()
        assertFalse(text(WIDE).isTextCut() || text(WIDE).isWordBroken())
    }

    @Test
    @Config(fontScale = 2f)
    fun `the action goes under a message whose words do not fit beside it`() {
        render(message = WIDE)

        assertTrue(text(WIDE).getUnclippedBoundsInRoot().bottom <= action().getUnclippedBoundsInRoot().top)
        assertFalse(text(UNDO).isTextCut())
        assertEquals(1, text(UNDO).textLayout().lineCount)
    }

    private fun assertInsideTheGround() {
        render(message = WIDE)

        assertTrue(text(WIDE).textLayout().lineCount > 2)
        assertEquals(setOf(colors.textPrimary), notice().cornersOfItsLines(text(WIDE)).toSet())
        assertEquals(setOf(colors.textPrimary), notice().cornersOfItsLines(text(UNDO)).toSet())
    }

    private fun notice(): SemanticsNodeInteraction = composeRule.onNodeWithTag(NOTICE)

    private fun action(): SemanticsNodeInteraction = composeRule.onNodeWithText(UNDO)

    private fun text(words: String): SemanticsNodeInteraction =
        composeRule.onNodeWithText(words, useUnmergedTree = true)

    private fun render(message: String = SAVED, hasAction: Boolean = true) {
        composeRule.setContent {
            ControlOnGround(isDark = isDark) {
                colors = LocalEmmColors.current
                CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) {
                    Notice(
                        message = message,
                        action = if (hasAction) LabeledAction(label = UNDO, onClick = { undone++ }) else null,
                        modifier = Modifier.testTag(NOTICE),
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }
}

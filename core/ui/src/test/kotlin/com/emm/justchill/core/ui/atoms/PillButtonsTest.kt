package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.cornersOfItsLines
import com.emm.justchill.core.ui.hasPixelOf
import com.emm.justchill.core.ui.hasPixelOtherThan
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

private const val MAIN: String = "Guardar cambios"
private const val CLOSING: String = "Listo"
private const val NEUTRAL: String = "Me pagó"
private const val DANGER: String = "Borrar categoría"
private const val LONG: String = "Entendido, hacer la copia en la nube"
private const val MARK: String = "mark"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class PillButtonsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var inkOfTheMark: Color = Color.Unspecified
    private var label: String by mutableStateOf(MAIN)
    private var isDark: Boolean by mutableStateOf(true)
    private var state: ButtonState by mutableStateOf(ButtonState.Enabled)
    private var taps: Int by mutableIntStateOf(0)

    @Test
    fun `a button sits on the ground of its kind`() {
        renderEachKind { ground: (EmmColors) -> Color, _: (EmmColors) -> Color ->
            assertEquals(ground(colors), button().colorAt(8.dp, 30.dp), "$label, dark is $isDark")
        }
    }

    @Test
    fun `a label is written in the ink of its kind`() {
        renderEachKind { _: (EmmColors) -> Color, ink: (EmmColors) -> Color ->
            assertTrue(button().hasPixelOf(ink(colors)), "$label, dark is $isDark")
        }
    }

    @Test
    fun `a button is 60dp tall`() {
        render()

        button().assertHeightIsEqualTo(60.dp)
    }

    @Test
    fun `the ends of a button are half circles`() {
        render()

        assertEquals(colors.bg, button().colorAt(7.dp, 7.dp))
        assertEquals(colors.accent, button().colorAt(10.dp, 10.dp))
    }

    @Test
    fun `a button says that it is one`() {
        render()

        button().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a long label is whole at font scale 1_3`() {
        label = LONG
        render()

        assertTrue(text().textLayout().lineCount > 1)
        assertFalse(text().isTextCut() || text().isWordBroken())
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a button grows with a label of several lines`() {
        label = LONG.repeat(2)
        render()

        button().assertHeightIsAtLeast(100.dp)
        assertFalse(text().isTextCut())
    }

    @Test
    fun `a disabled button leaves its colour for a quiet ground`() {
        state = ButtonState.Disabled
        render()

        inBothThemes { assertEquals(colors.surface2, button().colorAt(8.dp, 30.dp)) }
    }

    @Test
    fun `a disabled button is still readable`() {
        state = ButtonState.Disabled
        render()

        inBothThemes { assertTrue(button().hasPixelOf(colors.textSecondary)) }
    }

    @Test
    fun `a disabled button tells TalkBack that it is disabled`() {
        state = ButtonState.Disabled
        render()

        button().assertIsNotEnabled()
        button().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    @Test
    fun `a second tap on a busy button does nothing`() {
        render()
        button().performClick()

        state = ButtonState.Busy
        button().performClick()

        assertEquals(1, taps)
    }

    @Test
    fun `a busy button tells TalkBack that it is working`() {
        render()
        button().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))

        state = ButtonState.Busy

        button().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "En curso"))
    }

    @Test
    fun `a busy button keeps its width`() {
        render(isNarrow = true)
        val idle: DpRect = button().getUnclippedBoundsInRoot()

        state = ButtonState.Busy

        assertTrue(idle.width < 300.dp)
        assertEquals(idle, button().getUnclippedBoundsInRoot())
    }

    @Test
    fun `the label of a busy button does not move`() {
        render()
        val idle: DpRect = text().getUnclippedBoundsInRoot()

        state = ButtonState.Busy

        assertEquals(idle, text().getUnclippedBoundsInRoot())
    }

    @Test
    fun `a busy button turns a ring beside its label`() {
        render()
        val labelLeft: Dp = text().getUnclippedBoundsInRoot().left - button().getUnclippedBoundsInRoot().left

        state = ButtonState.Busy

        assertTrue(button().hasPixelOtherThan(colors.surface2, labelLeft - 24.dp..labelLeft - 8.dp, 22.dp..38.dp))
    }

    @Test
    fun `with no room beside the label the ring takes its place`() {
        render(isNarrow = true)

        state = ButtonState.Busy

        val middle: Dp = button().getUnclippedBoundsInRoot().width / 2
        assertTrue(button().hasPixelOtherThan(colors.surface2, middle - 8.dp..middle + 8.dp, 22.dp..38.dp))
        assertFalse(button().hasPixelOtherThan(colors.surface2, 16.dp..middle - 10.dp, 22.dp..38.dp))
        button().assertIsNotEnabled()
    }

    @Test
    fun `the ring takes the place of the mark of a busy button`() {
        render(hasMark = true)
        val idle: DpRect = text().getUnclippedBoundsInRoot()
        composeRule.onNodeWithTag(MARK, useUnmergedTree = true).assertExists()

        state = ButtonState.Busy

        composeRule.onNodeWithTag(MARK, useUnmergedTree = true).assertDoesNotExist()
        assertEquals(idle, text().getUnclippedBoundsInRoot())
    }

    @Test
    fun `the mark is given the ink of the button`() {
        render(hasMark = true)

        assertEquals(colors.onAccent, inkOfTheMark)
    }

    @Test
    @Config(fontScale = 2f)
    fun `every line of a label stays inside the ground at the largest font`() {
        label = "$LONG. $LONG"
        render()

        assertTrue(text().textLayout().lineCount > 2)
        assertEquals(setOf(colors.accent), button().cornersOfItsLines(text()).toSet())
    }

    private fun inBothThemes(check: () -> Unit) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            check()
        }
    }

    private fun button(): SemanticsNodeInteraction = composeRule.onNodeWithText(label)

    private fun text(): SemanticsNodeInteraction = composeRule.onNodeWithText(label, useUnmergedTree = true)

    private fun renderEachKind(check: ((EmmColors) -> Color, (EmmColors) -> Color) -> Unit) {
        render()
        val kinds: Map<String, Pair<(EmmColors) -> Color, (EmmColors) -> Color>> = mapOf(
            MAIN to Pair(EmmColors::accent, EmmColors::onAccent),
            CLOSING to Pair(EmmColors::textPrimary, EmmColors::bg),
            NEUTRAL to Pair(EmmColors::surface2, EmmColors::textPrimary),
            DANGER to Pair(EmmColors::danger, EmmColors::bg),
        )
        kinds.forEach { [kind: String, paint: Pair<(EmmColors) -> Color, (EmmColors) -> Color>] ->
            label = kind
            inBothThemes { check(paint.first, paint.second) }
        }
    }

    private fun render(isNarrow: Boolean = false, hasMark: Boolean = false) {
        composeRule.setContent {
            ControlOnGround(isDark = isDark) {
                colors = LocalEmmColors.current
                Box(modifier = if (isNarrow) Modifier.width(IntrinsicSize.Max) else Modifier) { Button(hasMark) }
            }
        }
        composeRule.waitForIdle()
    }

    @Composable
    private fun Button(hasMark: Boolean) {
        val onClick: () -> Unit = { taps++ }
        when (label) {
            NEUTRAL -> NeutralButton(label = label, onClick = onClick, state = state)

            DANGER -> DangerButton(label = label, onClick = onClick, state = state)

            CLOSING -> MainButton(
                label = label,
                onClick = onClick,
                ground = MainButtonGround.TextPrimary,
                state = state,
            )

            else -> MainButton(label = label, onClick = onClick, state = state, leading = if (hasMark) mark else null)
        }
    }

    private val mark: @Composable () -> Unit = {
        inkOfTheMark = LocalContentColor.current
        Box(modifier = Modifier.testTag(MARK).size(24.dp))
    }
}

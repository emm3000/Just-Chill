package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.cornersOfItsLines
import com.emm.justchill.core.ui.hasPixelOf
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
import com.emm.justchill.core.ui.talkBackNodes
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

private const val FOOD: String = "Comida"
private const val WIDE: String = "Estacionamiento"
private const val MARK: String = "mark"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class EmmChipTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var width: Dp? by mutableStateOf(null)

    @Test
    fun `a chip sits on surface1 in both themes`() {
        render()

        assertPainted(ground = EmmColors::surface1, ink = EmmColors::textPrimary)
    }

    @Test
    fun `a chosen chip takes the textPrimary ground in both themes`() {
        render(isSelected = true)

        assertPainted(ground = EmmColors::textPrimary, ink = EmmColors::bg)
    }

    @Test
    fun `a chip with something missing is written in textSecondary`() {
        render(tone = ChipTone.Muted)

        assertPainted(ground = EmmColors::surface1, ink = EmmColors::textSecondary)
    }

    @Test
    fun `a chip with something missing can still be pressed`() {
        var taps: Int = 0
        render(tone = ChipTone.Muted, onClick = { taps++ })

        chip().assertIsEnabled().performClick()

        assertEquals(1, taps)
    }

    @Test
    fun `a disabled chip is on surface2, says it is disabled and takes no press`() {
        var taps: Int = 0
        render(isEnabled = false, onClick = { taps++ })

        assertPainted(ground = EmmColors::surface2, ink = EmmColors::textSecondary)
        chip().assertIsNotEnabled().performClick()
        assertEquals(0, taps)
    }

    @Test
    fun `an outlined chip has the page behind it in both themes`() {
        render(tone = ChipTone.Outlined)

        assertPainted(ground = EmmColors::bg, ink = EmmColors::textPrimary)
        assertEquals(colors.borderFocus, chip().colorAt(40.dp, 1.dp))
    }

    @Test
    fun `a chip is 48dp to press`() {
        render(label = "S")

        chip("S").assertHeightIsEqualTo(48.dp)
        chip("S").assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun `a chip that is not a choice says nothing about being chosen`() {
        render()

        chip().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        chip().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
    }

    @Test
    fun `a chosen chip says so`() {
        render(isSelected = true)

        chip().assertIsSelected()
    }

    @Test
    fun `a chip that was not chosen says so`() {
        render(isSelected = false)

        chip().assertIsNotSelected()
    }

    @Test
    fun `a chip that saves says it before the press`() {
        val spoken: String = "Guardar S/ 18.00 en Comida"
        render(spokenLabel = spoken)

        composeRule.onNode(hasClickAction()).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(spoken)),
        )
        assertEquals(1, composeRule.onNodeWithContentDescription(spoken).talkBackNodes().size)
    }

    @Test
    fun `a chip that opens a list ends in an arrow`() {
        render(hasListArrow = true)

        val afterTheLabel: Dp = chip().getUnclippedBoundsInRoot().right - text(FOOD).getUnclippedBoundsInRoot().right
        assertEquals(40f, afterTheLabel.value, absoluteTolerance = 0.5f)
        assertEquals(1, chip().talkBackNodes().size)
    }

    @Test
    fun `the drawing goes before the label`() {
        render(leading = { Box(modifier = Modifier.testTag(MARK).size(24.dp)) })

        val markRight: Dp = composeRule.onNodeWithTag(MARK, useUnmergedTree = true).getUnclippedBoundsInRoot().right
        assertEquals(8f, (text(FOOD).getUnclippedBoundsInRoot().left - markRight).value, absoluteTolerance = 0.5f)
    }

    @Test
    fun `the drawing is given the ink of the chip`() {
        var given: Color = Color.Unspecified
        render(isSelected = true, leading = { given = LocalContentColor.current })

        assertEquals(colors.bg, given)
    }

    @Test
    @Config(fontScale = 2f)
    fun `both lines of a label stay inside the ground at the largest font`() {
        val label: String = "pago público"
        render(label = label, width = 130.dp)

        assertEquals(2, text(label).textLayout().lineCount)
        assertEquals(setOf(colors.surface1), chip(label).cornersOfItsLines(text(label)).toSet())
    }

    @Test
    fun `a label of two words keeps its size on two lines`() {
        val label: String = "Reparaciones del hogar"
        render(label = label, width = 140.dp)

        assertEquals(2, text(label).textLayout().lineCount)
        assertEquals(1f, shareOfItsSize(label), absoluteTolerance = 0.01f)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a word wider than half of a small phone shrinks until it is whole`() {
        render(label = WIDE, width = 156.dp)

        assertFalse(text(WIDE).isTextCut() || text(WIDE).isWordBroken())
        assertTrue(shareOfItsSize(WIDE) < 1f)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a label is whole in a row that scrolls`() {
        render(label = "Nov", isInRowThatScrolls = true)

        assertFalse(text("Nov").isTextCut() || text("Nov").isWordBroken())
        assertEquals(1, text("Nov").textLayout().lineCount)
    }

    @Test
    fun `a label never goes under 12sp`() {
        render(label = WIDE, width = 60.dp)

        assertEquals(12f / 15f, shareOfItsSize(WIDE), absoluteTolerance = 0.02f)
    }

    @Test
    fun `a label held to one line ends in an ellipsis instead of shrinking`() {
        val label: String = "Reparaciones del hogar"
        render(label = label, width = 140.dp, maxLines = 1, spokenLabel = "Nota: $label")

        val shown: TextLayoutResult = text(label).textLayout()
        assertEquals(1, shown.lineCount)
        assertTrue(shown.isLineEllipsized(0))
        composeRule.onNodeWithContentDescription("Nota: $label").assertExists()
        assertEquals(1f, shareOfItsSize(label), absoluteTolerance = 0.01f)
    }

    private fun shareOfItsSize(label: String): Float {
        val shown: Float = text(label).textLayout().multiParagraph.maxIntrinsicWidth
        width = 320.dp
        composeRule.waitForIdle()
        return shown / text(label).textLayout().multiParagraph.maxIntrinsicWidth
    }

    private fun assertPainted(ground: (EmmColors) -> Color, ink: (EmmColors) -> Color) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            assertEquals(ground(colors), chip().colorAt(24.dp, 6.dp), "dark is $dark")
            assertTrue(chip().hasPixelOf(ink(colors)), "dark is $dark")
        }
    }

    private fun chip(label: String = FOOD): SemanticsNodeInteraction = composeRule.onNodeWithText(label)

    private fun text(label: String): SemanticsNodeInteraction =
        composeRule.onNodeWithText(label, useUnmergedTree = true)

    private fun render(
        label: String = FOOD,
        tone: ChipTone = ChipTone.Filled,
        isSelected: Boolean? = null,
        isEnabled: Boolean = true,
        spokenLabel: String? = null,
        maxLines: Int = 2,
        leading: (@Composable () -> Unit)? = null,
        hasListArrow: Boolean = false,
        width: Dp? = null,
        isInRowThatScrolls: Boolean = false,
        onClick: () -> Unit = {},
    ) {
        this.width = width
        composeRule.setContent {
            ControlOnGround(isDark = isDark) {
                colors = LocalEmmColors.current
                val room: Dp? = this.width
                val scroll: ScrollState = rememberScrollState()
                Box(
                    modifier = Modifier
                        .then(if (room == null) Modifier else Modifier.width(room))
                        .then(if (isInRowThatScrolls) Modifier.horizontalScroll(scroll) else Modifier),
                ) {
                    EmmChip(
                        label = label,
                        onClick = onClick,
                        modifier = if (room == null) Modifier else Modifier.fillMaxWidth(),
                        tone = tone,
                        isSelected = isSelected,
                        isEnabled = isEnabled,
                        spokenLabel = spokenLabel,
                        hasListArrow = hasListArrow,
                        maxLines = maxLines,
                        leading = leading,
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }
}

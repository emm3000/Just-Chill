package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
import com.emm.justchill.core.ui.textLayout
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val SHORT: String = "Guardar"
private const val LONG: String = "Crear «Cuidado personal, salud y seguros»"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class StickyCTATest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a long label keeps a margin on both sides`() {
        assertKeepsMargins()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a long label keeps a margin on both sides at font scale 1_3`() {
        assertKeepsMargins()
    }

    @Test
    @Config(fontScale = 2f)
    fun `a long label keeps a margin on both sides at the largest font`() {
        assertKeepsMargins()
    }

    @Test
    @Config(fontScale = 2f)
    fun `a loading label keeps a margin on both sides at the largest font`() {
        assertKeepsMargins(CtaInteraction.Loading)
    }

    @Test
    @Config(fontScale = 2f)
    fun `a long label wraps between words at the largest font`() {
        render(LONG)

        assertFalse(text(LONG).isTextCut() || text(LONG).isWordBroken())
    }

    @Test
    fun `a short label leaves the button at its own height`() {
        render(SHORT)

        assertEquals(CtaHeight.value, boundsOfButton(SHORT).height.value, absoluteTolerance = 0.5f)
    }

    @Test
    @Config(fontScale = 2f)
    fun `a label with no end stops the button at three lines`() {
        val endless: String = "Crear «${"Supermercado ".repeat(20)}»"
        render(endless)

        assertTrue(boundsOfButton(endless).height < 160.dp)
    }

    @Test
    @Config(fontScale = 2f)
    fun `the lines of a wrapped label are centred`() {
        render(LONG)

        val layout: TextLayoutResult = text(LONG).textLayout()
        val gaps: List<Float> = (0 until layout.lineCount).map { line: Int ->
            layout.getLineLeft(line) - (layout.size.width - layout.getLineRight(line))
        }
        assertTrue(layout.lineCount > 1 && gaps.all { abs(it) <= 2f }, "left minus right, by line: $gaps")
    }

    @Test
    fun `a parent can ask the button for its height`() {
        composeRule.setContent {
            EmmTheme { Box(Modifier.height(IntrinsicSize.Min)) { StickyCTA(label = SHORT, onClick = {}) } }
        }

        assertEquals(CtaHeight.value, boundsOfButton(SHORT).height.value, absoluteTolerance = 0.5f)
    }

    private fun assertKeepsMargins(interaction: CtaInteraction = CtaInteraction.Enabled) {
        render(LONG, interaction)

        val button: DpRect = boundsOfButton(LONG)
        val label: DpRect = text(LONG).getUnclippedBoundsInRoot()
        assertTrue(label.left - button.left >= 16.dp, "left of $label in $button")
        assertTrue(button.right - label.right >= 16.dp, "right of $label in $button")
    }

    private fun boundsOfButton(label: String): DpRect = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()

    private fun text(label: String): SemanticsNodeInteraction =
        composeRule.onNodeWithText(label, useUnmergedTree = true)

    private fun render(label: String, interaction: CtaInteraction = CtaInteraction.Enabled) {
        composeRule.setContent { EmmTheme { StickyCTA(label = label, onClick = {}, interaction = interaction) } }
    }
}

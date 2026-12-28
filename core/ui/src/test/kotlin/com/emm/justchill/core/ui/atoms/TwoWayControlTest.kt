package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.colorAt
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

private const val SPEND: String = "Gasto"
private const val INCOME: String = "Ingreso"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class TwoWayControlTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var selected: String by mutableStateOf(SPEND)

    @Test
    fun `the chosen half takes the textPrimary ground in both themes`() {
        render()

        inBothThemes {
            assertEquals(colors.textPrimary, half(SPEND).colorAt(24.dp, 6.dp))
            assertTrue(half(SPEND).hasPixelOf(colors.bg))
        }
    }

    @Test
    fun `the other half stays on surface1 in both themes`() {
        render()

        inBothThemes {
            assertEquals(colors.surface1, half(INCOME).colorAt(24.dp, 6.dp))
            assertTrue(half(INCOME).hasPixelOf(colors.textSecondary))
        }
    }

    @Test
    fun `pressing the other half chooses it`() {
        render()

        half(INCOME).performClick()

        half(INCOME).assertIsSelected()
        half(SPEND).assertIsNotSelected()
    }

    @Test
    fun `each half says that it is one of two`() {
        render()

        listOf(SPEND, INCOME).forEach { label: String ->
            half(label).assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        }
    }

    @Test
    fun `each half is 48dp to press`() {
        render("Sí", "No")

        listOf("Sí", "No").forEach { label: String ->
            half(label).assertHeightIsEqualTo(48.dp)
            half(label).assertWidthIsAtLeast(48.dp)
        }
    }

    @Test
    fun `the control is as wide as its labels`() {
        render()

        assertTrue(boundsOf(INCOME).right < 260.dp)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `the pairs the plan draws share one line at font scale 1_3`() {
        render("Presté", "Me prestaron")

        assertEquals(boundsOf("Presté").top, boundsOf("Me prestaron").top)
    }

    @Test
    fun `the halves go one under the other when they do not fit`() {
        render(width = 140.dp)

        assertEquals(boundsOf(SPEND).bottom, boundsOf(INCOME).top)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a label wider than the control wraps between words`() {
        val long: String = "Transferencia a otra cuenta"
        render(SPEND, long, width = 200.dp)

        assertFalse(text(long).isTextCut() || text(long).isWordBroken())
        half(long).assertHeightIsAtLeast(48.dp)
    }

    private fun inBothThemes(check: () -> Unit) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            check()
        }
    }

    private fun boundsOf(label: String): DpRect = half(label).getUnclippedBoundsInRoot()

    private fun half(label: String): SemanticsNodeInteraction = composeRule.onNodeWithText(label)

    private fun text(label: String): SemanticsNodeInteraction =
        composeRule.onNodeWithText(label, useUnmergedTree = true)

    private fun render(first: String = SPEND, second: String = INCOME, width: Dp = 320.dp) {
        selected = first
        composeRule.setContent {
            ControlOnGround(isDark = isDark) {
                colors = LocalEmmColors.current
                Box(modifier = Modifier.width(width)) {
                    TwoWayControl(
                        first = first,
                        second = second,
                        selected = selected,
                        onSelect = { selected = it },
                        label = { it },
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }
}

package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.hasPixelOtherThan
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

private const val LABEL: String = "Enviar otra vez"

private const val LINE: String = "line"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class InlineActionTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isBusy: Boolean by mutableStateOf(false)

    @Test
    fun `a busy action turns a ring after its label`() {
        render()
        assertFalse(hasRing())

        isBusy = true

        assertTrue(hasRing())
    }

    @Test
    fun `the label of a busy action does not move`() {
        render()
        val idle: DpRect = text().getUnclippedBoundsInRoot()

        isBusy = true

        assertEquals(idle, text().getUnclippedBoundsInRoot())
    }

    @Test
    fun `a busy action tells TalkBack that it is working`() {
        render()
        button().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))

        isBusy = true

        button().assertIsNotEnabled()
        button().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "En curso"))
    }

    private fun hasRing(): Boolean {
        val line: DpRect = composeRule.onNodeWithTag(LINE).getUnclippedBoundsInRoot()
        val afterLabel: Dp = text().getUnclippedBoundsInRoot().right - line.left
        return composeRule.onNodeWithTag(LINE)
            .hasPixelOtherThan(colors.bg, afterLabel + 4.dp..afterLabel + 28.dp, 16.dp..36.dp)
    }

    private fun button(): SemanticsNodeInteraction = composeRule.onNodeWithText(LABEL)

    private fun text(): SemanticsNodeInteraction = composeRule.onNodeWithText(LABEL, useUnmergedTree = true)

    private fun render() {
        composeRule.setContent {
            ControlOnGround {
                colors = LocalEmmColors.current
                Box(modifier = Modifier.testTag(LINE).fillMaxWidth().padding(start = 16.dp)) {
                    InlineAction(action = LabeledAction(label = LABEL, onClick = {}), isBusy = isBusy)
                }
            }
        }
        composeRule.waitForIdle()
    }
}

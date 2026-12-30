package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.colorAt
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

private const val NOTICE: String = "notice"
private const val TITLE: String = "Puede que falte lo último"
private const val OUTDATED: String = "No pudimos volver a leer tus deudas."
private const val RETRY: String = "Reintentar"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class OutdatedRowsNoticeTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var pressed: Int = 0

    @Test
    fun `a warning sits on the ground of its status with its icon`() {
        render { Notice() }

        inBothThemes { name: String ->
            assertEquals(colors.warningGround, notice().colorAt(160.dp, 8.dp), name)
            assertTrue(notice().hasPixelOf(colors.warning), name)
        }
    }

    @Test
    fun `only the title of a block is a heading`() {
        render { Notice() }

        assertEquals(3, notice().talkBackNodes().size)
        composeRule.onNodeWithText(TITLE).assert(isHeading())
        composeRule.onNodeWithText(OUTDATED).assert(isHeading().not())
        composeRule.onNodeWithText(RETRY).assert(hasClickAction())
    }

    @Test
    fun `a block that appears is read aloud`() {
        render { Notice() }

        listOf(TITLE, OUTDATED).forEach { words: String -> composeRule.onNodeWithText(words).assert(isPoliteRegion()) }
    }

    @Test
    fun `the action starts under the words`() {
        render { Notice() }

        assertEquals(boundsOf(TITLE).left, boundsOf(RETRY).left)
        composeRule.onNodeWithText(RETRY).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `the action is underlined because it has the ground of the block`() {
        render { Notice() }

        assertEquals(TextDecoration.Underline, text(RETRY).textLayout().layoutInput.style.textDecoration)
    }

    @Test
    fun `pressing the action runs it`() {
        render { Notice() }

        composeRule.onNodeWithText(RETRY).performClick()

        assertEquals(1, pressed)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word is whole at font scale 1_3`() {
        render { Notice() }

        listOf(TITLE, OUTDATED, RETRY).forEach { words: String ->
            assertFalse(text(words).isTextCut() || text(words).isWordBroken(), words)
        }
    }

    @Composable
    private fun Notice() {
        OutdatedRowsNotice(text = OUTDATED, onRetry = { pressed++ }, modifier = Modifier.testTag(NOTICE))
    }

    private fun inBothThemes(check: (name: String) -> Unit) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            check("dark is $dark")
        }
    }

    private fun isPoliteRegion(): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun notice(): SemanticsNodeInteraction = composeRule.onNodeWithTag(NOTICE)

    private fun text(words: String): SemanticsNodeInteraction =
        composeRule.onNodeWithText(words, useUnmergedTree = true)

    private fun boundsOf(words: String): DpRect = text(words).getUnclippedBoundsInRoot()

    private fun render(content: @Composable () -> Unit) {
        composeRule.setContent {
            ControlOnGround(isDark = isDark) {
                colors = LocalEmmColors.current
                content()
            }
        }
        composeRule.waitForIdle()
    }
}

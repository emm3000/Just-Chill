package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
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

private const val BLOCK: String = "block"
private const val TITLE: String = "Tu copia tiene 12 días"
private const val LOSS: String = "Si pierdes el teléfono, pierdes lo que anotaste desde el 15 de diciembre."
private const val OUTDATED: String = "No pudimos volver a leer tus deudas."
private const val MAKE_A_COPY: String = "Hacer una copia"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class NoticeBlockTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var pressed: Int = 0

    @Test
    fun `a block sits on surface1`() {
        render { Block(modifier = Modifier.testTag(BLOCK)) { Box(Modifier.height(48.dp)) } }

        inBothThemes { name: String -> assertEquals(colors.surface1, block().colorAt(160.dp, 8.dp), name) }
    }

    @Test
    fun `a warning sits on the ground of its status with its icon`() {
        render { Notice(NoticeBlockTone.Warning) }

        inBothThemes { name: String ->
            assertEquals(colors.warningGround, block().colorAt(160.dp, 8.dp), name)
            assertTrue(block().hasPixelOf(colors.warning), name)
        }
    }

    @Test
    fun `a failure sits on the ground of its status with its icon`() {
        render { Notice(NoticeBlockTone.Danger) }

        inBothThemes { name: String ->
            assertEquals(colors.dangerGround, block().colorAt(160.dp, 8.dp), name)
            assertTrue(block().hasPixelOf(colors.danger), name)
        }
    }

    @Test
    fun `only the title of a block is a heading`() {
        render { Notice(NoticeBlockTone.Warning) }

        assertEquals(3, block().talkBackNodes().size)
        composeRule.onNodeWithText(TITLE).assert(isHeading())
        composeRule.onNodeWithText(LOSS).assert(isHeading().not())
        composeRule.onNodeWithText(MAKE_A_COPY).assert(hasClickAction())
    }

    @Test
    fun `a block that appears is read aloud`() {
        render { Notice(NoticeBlockTone.Warning) }

        listOf(TITLE, LOSS).forEach { words: String -> composeRule.onNodeWithText(words).assert(isPoliteRegion()) }
    }

    @Test
    fun `the action starts under the words`() {
        render { Notice(NoticeBlockTone.Warning) }

        assertEquals(boundsOf(TITLE).left, boundsOf(MAKE_A_COPY).left)
        composeRule.onNodeWithText(MAKE_A_COPY).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `the action is underlined because it has the ground of the block`() {
        render { Notice(NoticeBlockTone.Warning) }

        assertEquals(TextDecoration.Underline, text(MAKE_A_COPY).textLayout().layoutInput.style.textDecoration)
    }

    @Test
    fun `pressing the action runs it`() {
        render { Notice(NoticeBlockTone.Warning) }

        composeRule.onNodeWithText(MAKE_A_COPY).performClick()

        assertEquals(1, pressed)
    }

    @Test
    fun `a busy action does not run twice`() {
        var isBusy: Boolean by mutableStateOf(false)
        render {
            NoticeBlock(
                title = TITLE,
                text = LOSS,
                tone = NoticeBlockTone.Warning,
                action = NoticeBlockAction(
                    label = MAKE_A_COPY,
                    isBusy = isBusy,
                    onClick = {
                        pressed++
                        isBusy = true
                    },
                ),
            )
        }

        repeat(2) { composeRule.onNodeWithText(MAKE_A_COPY).performClick() }

        assertEquals(1, pressed)
        composeRule.onNodeWithText(MAKE_A_COPY).assertIsNotEnabled().assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "En curso"),
        )
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word is whole at font scale 1_3`() {
        render { Notice(NoticeBlockTone.Warning) }

        listOf(TITLE, LOSS, MAKE_A_COPY).forEach { words: String ->
            assertFalse(text(words).isTextCut() || text(words).isWordBroken(), words)
        }
    }

    @Test
    fun `a page that keeps older rows says that the last ones may be missing`() {
        render { OutdatedRowsNotice(text = OUTDATED, onRetry = { pressed++ }) }

        composeRule.onNodeWithText("Puede que falte lo último").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(1, pressed)
    }

    @Composable
    private fun Notice(tone: NoticeBlockTone) {
        NoticeBlock(
            title = TITLE,
            text = LOSS,
            tone = tone,
            action = NoticeBlockAction(label = MAKE_A_COPY, isBusy = false, onClick = { pressed++ }),
            modifier = Modifier.testTag(BLOCK),
        )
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

    private fun block(): SemanticsNodeInteraction = composeRule.onNodeWithTag(BLOCK)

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

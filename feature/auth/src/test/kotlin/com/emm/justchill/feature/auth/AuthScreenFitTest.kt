package com.emm.justchill.feature.auth

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private const val SCREEN: String = "screen"

private const val SMALLEST_TARGET_DP: Float = 48f

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AuthScreenFitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var shown: Shown by mutableStateOf(Shown(name = "Entrar", isDark = true))
    private lateinit var colors: EmmColors

    @Test
    fun `no text is cut in any state`() {
        inEveryState { name: String ->
            val layouts: List<TextLayoutResult> = textLayouts()

            assertTrue(layouts.size > 2, "$name: found ${layouts.size} texts")
            layouts.forEach { layout: TextLayoutResult ->
                val text: String = layout.layoutInput.text.text
                assertFalse(layout.isCut(), "$name: \"$text\" is cut")
                assertFalse(layout.breaksAWord(), "$name: \"$text\" breaks a word")
            }
        }
    }

    @Test
    fun `everything that can be pressed is reached whole in every state`() {
        inEveryState { name: String ->
            val pressable: SemanticsNodeInteractionCollection = composeRule.onAllNodes(hasClickAction())
            val count: Int = pressable.fetchSemanticsNodes().size

            assertTrue(count > 2, "$name: found $count")
            repeat(count) { index: Int ->
                val isInThePage: Boolean = pressable[index].fetchSemanticsNode().isInsideAScroll()
                if (isInThePage) pressable[index].performScrollTo()
                val node: SemanticsNode = pressable[index].assertIsDisplayed().fetchSemanticsNode()
                val bounds: Rect = node.boundsInRoot
                val density: Float = node.layoutInfo.density.density

                assertEquals(node.size.height.toFloat(), bounds.height, 1f, "$name: target $index is cut")
                assertTrue(bounds.height / density >= SMALLEST_TARGET_DP, "$name: target $index is ${bounds.height}")
                assertTrue(bounds.width / density >= SMALLEST_TARGET_DP, "$name: target $index is ${bounds.width}")
            }
        }
    }

    @Test
    fun `the page takes the ground of its theme in every state`() {
        val grounds: MutableSet<Color> = mutableSetOf()

        inEveryState { name: String ->
            val pixels: PixelMap = composeRule.onNodeWithTag(SCREEN).captureToImage().toPixelMap()

            assertEquals(colors.bg, pixels[1, pixels.height / 2], name)
            grounds.add(colors.bg)
        }

        assertEquals(2, grounds.size)
    }

    @Test
    fun `a failure is written in the danger ink of its theme`() {
        val inks: MutableSet<Color> = mutableSetOf()

        inEveryState { name: String ->
            val failure: String = authScreenStates.getValue(shown.name).failureText() ?: return@inEveryState

            val written: TextLayoutResult = textLayouts().single { it.layoutInput.text.text == failure }

            assertEquals(colors.danger, written.layoutInput.style.color, name)
            assertNotEquals(colors.textPrimary, written.layoutInput.style.color, name)
            inks.add(written.layoutInput.style.color)
        }

        assertEquals(2, inks.size)
    }

    private fun inEveryState(check: (String) -> Unit) {
        renderScreen()
        listOf(true, false).forEach { isDark: Boolean ->
            authScreenStates.keys.forEach { name: String ->
                shown = Shown(name = name, isDark = isDark)
                composeRule.waitForIdle()
                check(if (isDark) "$name, Oscuro" else "$name, Claro")
            }
        }
    }

    private fun textLayouts(): List<TextLayoutResult> =
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .map { node: SemanticsNode ->
                val layouts: MutableList<TextLayoutResult> = mutableListOf()
                val read: ((MutableList<TextLayoutResult>) -> Boolean)? =
                    node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action
                composeRule.runOnUiThread { read?.invoke(layouts) }
                layouts.single()
            }

    private fun renderScreen() {
        composeRule.setContent {
            val density: Float = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 1.3f)) {
                key(shown) {
                    EmmTheme(isDark = shown.isDark) {
                        colors = LocalEmmColors.current
                        Box(modifier = Modifier.requiredSize(width = 360.dp, height = 640.dp).testTag(SCREEN)) {
                            AuthContent(state = authScreenStates.getValue(shown.name), onIntent = {}, onBack = {})
                        }
                    }
                }
            }
        }
    }

    private fun SemanticsNode.isInsideAScroll(): Boolean =
        generateSequence(parent) { it.parent }.any(hasScrollAction()::matches)

    private fun TextLayoutResult.isCut(): Boolean {
        val isNarrowed: Boolean = lineCount == 1 && multiParagraph.maxIntrinsicWidth > size.width
        return isNarrowed || didOverflowHeight || isLineEllipsized(lineCount - 1)
    }

    private fun TextLayoutResult.breaksAWord(): Boolean {
        val text: String = layoutInput.text.text
        return (0 until lineCount - 1).any { line: Int -> !text[getLineEnd(line) - 1].isWhitespace() }
    }

    private fun AuthUiState.failureText(): String? = when (this) {
        is AuthUiState.Form -> failure?.message
        is AuthUiState.CheckEmail -> resendFailure
    }

    private data class Shown(val name: String, val isDark: Boolean)
}

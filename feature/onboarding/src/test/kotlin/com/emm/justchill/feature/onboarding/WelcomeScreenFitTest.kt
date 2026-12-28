package com.emm.justchill.feature.onboarding

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private const val PAGE: String = "page"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class WelcomeScreenFitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val smallPhoneWithLargeLetters = Shown(height = 640.dp, fontScale = 1.3f)
    private val smallPhone = Shown(height = 640.dp, fontScale = 1f)
    private val smallPhoneBetweenItsBars = Shown(height = 568.dp, fontScale = 1.3f)
    private val shortWindowWithLargeLetters = Shown(height = 540.dp, fontScale = 1.3f)

    private var shown: Shown by mutableStateOf(smallPhoneWithLargeLetters)
    private lateinit var colors: EmmColors

    @Test
    fun `no text is cut or broken on a small phone with large letters`() {
        inEveryState(smallPhoneWithLargeLetters) { name: String ->
            val layouts: List<TextLayoutResult> = textLayouts()

            assertEquals(6, layouts.size, name)
            layouts.forEach { layout: TextLayoutResult ->
                val text: String = layout.layoutInput.text.text
                assertFalse(layout.isCut(), "$name: \"$text\" is cut")
                assertFalse(layout.breaksAWord(), "$name: \"$text\" breaks a word")
            }
        }
    }

    @Test
    fun `everything is seen without scrolling between the bars of a small phone`() {
        inEveryState(smallPhoneBetweenItsBars) {
            composeRule.onNodeWithText("JustChill").assertIsDisplayed()
            composeRule.onNodeWithText("Anota lo que gastas y relájate").assertIsDisplayed()
            composeRule.onNodeWithText("Escribe cuánto fue, toca en qué, y listo.").assertIsDisplayed()
            composeRule.onNodeWithText("Anotar mi primer gasto").assertIsDisplayed()
            composeRule.onNodeWithText("Sin cuenta ni anuncios. Funciona sin internet.").assertIsDisplayed()
        }
    }

    @Test
    fun `the line of the mark comes from the edge of a small phone`() {
        inEveryState(smallPhone) { name: String -> assertTrue(markPixelsAtTheEdge() > 0, name) }
    }

    @Test
    fun `the mark is thinner when large letters leave it less room`() {
        render()
        val wholeMark: Int = markPixelsAtTheEdge(smallPhone)

        val smallerMark: Int = markPixelsAtTheEdge(smallPhoneWithLargeLetters)

        assertTrue(smallerMark in 1 until wholeMark, "$smallerMark of $wholeMark")
    }

    @Test
    fun `the mark leaves when the words need its room`() {
        render()
        assertNotEquals(0, markPixelsAtTheEdge(smallPhone))

        assertEquals(0, markPixelsAtTheEdge(shortWindowWithLargeLetters))
    }

    private fun markPixelsAtTheEdge(next: Shown): Int {
        shown = next
        composeRule.waitForIdle()
        return markPixelsAtTheEdge()
    }

    private fun markPixelsAtTheEdge(): Int {
        val page: PixelMap = composeRule.onNodeWithTag(PAGE).captureToImage().toPixelMap()
        return (0 until page.height).count { y: Int -> page[0, y] == colors.accentInk }
    }

    private fun inEveryState(window: Shown, check: (String) -> Unit) {
        render()
        val grounds: MutableSet<Color> = mutableSetOf()
        for (isDark: Boolean in listOf(true, false)) {
            for (isBringingCopy: Boolean in listOf(true, false)) {
                shown = window.copy(isDark = isDark, isBringingCopy = isBringingCopy)
                composeRule.waitForIdle()
                grounds += colors.bg
                check(shown.toString())
            }
        }
        assertEquals(2, grounds.size)
    }

    private fun textLayouts(): List<TextLayoutResult> = composeRule
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .map { node: SemanticsNode ->
            val layouts: MutableList<TextLayoutResult> = mutableListOf()
            val _: Boolean? = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
            layouts.single()
        }

    private fun render() {
        composeRule.setContent {
            val density: Float = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, shown.fontScale)) {
                key(shown) {
                    EmmTheme(isDark = shown.isDark) {
                        colors = LocalEmmColors.current
                        Box(modifier = Modifier.requiredSize(width = 360.dp, height = shown.height).testTag(PAGE)) {
                            WelcomeScreen(
                                isBringingCopy = shown.isBringingCopy,
                                onFirstSpendClick = {},
                                onBringCopyClick = {},
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun TextLayoutResult.isCut(): Boolean {
        val isNarrowed: Boolean = lineCount == 1 && multiParagraph.maxIntrinsicWidth > size.width
        return isNarrowed || didOverflowHeight || isLineEllipsized(lineCount - 1)
    }

    private fun TextLayoutResult.breaksAWord(): Boolean {
        val text: String = layoutInput.text.text
        return (0 until lineCount - 1).any { line: Int -> !text[getLineEnd(line) - 1].isWhitespace() }
    }

    private data class Shown(
        val height: Dp,
        val fontScale: Float,
        val isDark: Boolean = true,
        val isBringingCopy: Boolean = false,
    )
}

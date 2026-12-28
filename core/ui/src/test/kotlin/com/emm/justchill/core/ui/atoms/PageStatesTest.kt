package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.colorsDownTheMiddle
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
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

private const val EMPTY: String = "Cuentas claras"
private const val WHAT_WILL_BE_THERE: String =
    "Nadie te debe y no debes nada. Si prestas o te prestan, anótalo aquí. " +
        "Si pagaste por todos, abre ese gasto y repártelo."
private const val FILL_IT: String = "Anotar una deuda"
private const val FAILED: String = "No pudimos leer tus movimientos"
private const val RETRY: String = "Reintentar"
private const val LOADING: String = "Cargando"
private const val TWO_FRAMES_MS: Long = 32
private const val PIXELS_PER_DP: Float = 3f
private const val DOT_OVER_THE_LINE_DP: Float = 111f
private const val PADDING_UNDER_THE_TEXT_DP: Float = 40f

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class PageStatesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var pressed: Int = 0

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of an empty page is whole on the smallest phone at font scale 1_3`() {
        render { Empty() }

        listOf(EMPTY, WHAT_WILL_BE_THERE, FILL_IT).forEach(::assertWhole)
    }

    @Test
    @Config(qualifiers = "w360dp-h400dp-xxhdpi", fontScale = 1.3f)
    fun `an empty page scrolls to its action when the window is short`() {
        render { Empty() }

        composeRule.onNodeWithText(FILL_IT).performScrollTo().assertIsDisplayed().performClick()

        assertEquals(1, pressed)
    }

    @Test
    fun `an empty page stands in the middle`() {
        render { EmptyState(title = EMPTY, text = "Nadie te debe") }

        val lineTop: Int = composeRule.onRoot().colorsDownTheMiddle().indexOf(colors.surface2)
        val aboveTheMark: Float = lineTop / PIXELS_PER_DP - DOT_OVER_THE_LINE_DP
        val underTheText: Float = 640 - boundsOf("Nadie te debe").bottom.value - PADDING_UNDER_THE_TEXT_DP
        assertEquals(underTheText, aboveTheMark, absoluteTolerance = 1f)
    }

    @Test
    fun `the title of an empty page is a heading`() {
        render { Empty() }

        composeRule.onNodeWithText(EMPTY).assert(isHeading())
    }

    @Test
    fun `a page that failed offers the way to try again`() {
        render { FailedState(title = FAILED, isRetrying = false, onRetry = { pressed++ }) }

        composeRule.onNodeWithText(FAILED).assert(isHeading())
        composeRule.onNodeWithText(RETRY).performClick()

        assertEquals(1, pressed)
    }

    @Test
    fun `a page that is trying again does not try twice`() {
        var isRetrying: Boolean by mutableStateOf(false)
        render {
            FailedState(
                title = FAILED,
                isRetrying = isRetrying,
                onRetry = {
                    pressed++
                    isRetrying = true
                },
            )
        }

        repeat(2) { composeRule.onNodeWithText(RETRY).performClick() }

        assertEquals(1, pressed)
        composeRule.onNodeWithText(RETRY).assertIsNotEnabled().assert(saysItIsBusy())
    }

    @Test
    fun `a search that found nothing starts at the top without the mark`() {
        render { EmptyState(title = EMPTY, text = "Prueba con otra palabra", look = EmptyStateLook.SearchResults) }

        assertEquals(24.dp, boundsOf(EMPTY).top)
        assertFalse(colors.surface2 in composeRule.onRoot().colorsDownTheMiddle())
    }

    @Test
    fun `a failure is read aloud when it appears`() {
        render { FailedState(title = FAILED, isRetrying = false, onRetry = {}) }

        composeRule.onNodeWithText(FAILED).assert(isPoliteRegion())
    }

    @Test
    fun `the button to try again is as wide as its words need`() {
        render { FailedState(title = FAILED, isRetrying = false, onRetry = {}) }

        val button: DpRect = composeRule.onNodeWithText(RETRY).getUnclippedBoundsInRoot()
        val words: DpRect = boundsOf(RETRY)
        assertEquals(20.dp, button.left)
        assertEquals(16f, (words.left - button.left).value, absoluteTolerance = 1f)
        assertEquals(16f, (button.right - words.right).value, absoluteTolerance = 1f)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of a failure is whole on the smallest phone at font scale 1_3`() {
        render { FailedState(title = FAILED, isRetrying = false, onRetry = {}) }

        listOf(FAILED, RETRY).forEach(::assertWhole)
        composeRule.onNodeWithText(RETRY).assertIsDisplayed()
    }

    @Test
    fun `a read of 299 ms never shows that it is loading`() {
        composeRule.mainClock.autoAdvance = false
        render { LoadingState() }

        composeRule.mainClock.advanceTimeBy(NOTICEABLE_WAIT_MS - 1 - composeRule.mainClock.currentTime)

        loading().assertDoesNotExist()
    }

    @Test
    fun `a longer read says that it is loading`() {
        composeRule.mainClock.autoAdvance = false
        render { LoadingState() }

        composeRule.mainClock.advanceTimeBy(NOTICEABLE_WAIT_MS + TWO_FRAMES_MS)

        loading().assertExists().assert(isPoliteRegion())
    }

    @Composable
    private fun Empty() {
        EmptyState(
            title = EMPTY,
            text = WHAT_WILL_BE_THERE,
            action = { NeutralButton(label = FILL_IT, onClick = { pressed++ }) },
        )
    }

    private fun saysItIsBusy(): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "En curso")

    private fun isPoliteRegion(): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun loading(): SemanticsNodeInteraction = composeRule.onNodeWithContentDescription(LOADING)

    private fun assertWhole(words: String) {
        val text: SemanticsNodeInteraction = composeRule.onNodeWithText(words, useUnmergedTree = true)
        assertFalse(text.isTextCut() || text.isWordBroken(), words)
    }

    private fun boundsOf(words: String): DpRect =
        composeRule.onNodeWithText(words, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun render(state: @Composable () -> Unit) {
        composeRule.setContent {
            EmmTheme {
                colors = LocalEmmColors.current
                Box(modifier = Modifier.fillMaxSize().background(colors.bg)) { state() }
            }
        }
        composeRule.waitForIdle()
    }
}

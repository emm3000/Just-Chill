package com.emm.justchill.shell

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.home.HomeRoute
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val PIXELS_PER_DP: Float = 3f
private val ROUNDING: Dp = 1.dp
private val PLACES: List<String> = listOf("Inicio", "Resumen", "Deudas")
private val NAMES: List<String> = PLACES + "Anotar"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class AppBottomBarFitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var drawnFontScale: Float by mutableFloatStateOf(1f)
    private var isDark: Boolean by mutableStateOf(true)

    @Test
    fun `every name is whole at every font scale`() = forEachLook { look: String ->
        NAMES.forEach { name: String ->
            val drawn: TextLayoutResult = layoutOf(name)
            assertEquals(1, drawn.lineCount, "$name is broken in $look")
            assertTrue(drawn.multiParagraph.maxIntrinsicWidth <= drawn.size.width, "$name is narrowed in $look")
            assertFalse(drawn.didOverflowHeight, "$name is cut in $look")
        }
    }

    @Test
    fun `every place is a 48dp target at every font scale`() = forEachLook { look: String ->
        PLACES.forEach { name: String ->
            val place: DpRect = composeRule.tab(name).getUnclippedBoundsInRoot()
            assertTrue(place.width >= 48.dp && place.height >= 48.dp, "$name is $place in $look")
        }
    }

    @Test
    fun `nothing of the bar leaves the window or touches its neighbour at every font scale`() =
        forEachLook { look: String ->
            val keys: List<DpRect> = PLACES.map { name: String -> composeRule.tab(name).getUnclippedBoundsInRoot() } +
                composeRule.onNodeWithContentDescription("Anotar movimiento").getUnclippedBoundsInRoot()

            keys.zipWithNext().forEach { [left: DpRect, right: DpRect] ->
                assertTrue(left.right <= right.left + ROUNDING, "$left meets $right in $look")
            }
            assertTrue(keys.first().left >= 12.dp && keys.last().right <= 348.dp, "$keys in $look")
        }

    private fun layoutOf(text: String): TextLayoutResult {
        val layouts: MutableList<TextLayoutResult> = mutableListOf()
        composeRule.onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> assertTrue(read(layouts)) }
        return layouts.single()
    }

    private fun forEachLook(check: (String) -> Unit) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(PIXELS_PER_DP, drawnFontScale)) {
                EmmTheme(isDark = isDark) {
                    AppBottomBar(current = HomeRoute, onSelectTab = {}, onAdd = {})
                }
            }
        }
        listOf(true, false).forEach { dark: Boolean ->
            listOf(1f, 1.3f, 2f).forEach { scale: Float ->
                isDark = dark
                drawnFontScale = scale
                composeRule.waitForIdle()
                check("dark=$dark at $scale")
            }
        }
    }
}

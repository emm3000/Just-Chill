package com.emm.justchill.feature.loan.personchooser

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.chips.ChipGridFit
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val GRID: String = "grid"

private const val LEAST_CONTRAST: Float = 4.5f

private const val INITIAL_LEFT_DP: Int = 12

private const val INITIAL_SIZE_DP: Int = 32

private const val GLYPH_REACH_DP: Int = 8

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "+xxhdpi")
class PersonInitialContrastTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val presses: Map<String, PersonChipPress> = mapOf(
        "chosen" to PersonChipPress.Choose(chosen = "Ana"),
        "not chosen" to PersonChipPress.Choose(chosen = "Luis"),
        "saving" to PersonChipPress.Save(LoanDirection.Lent, Money(5_000L)),
        "with no amount" to PersonChipPress.Save(LoanDirection.Lent, Money.Zero),
    )
    private var press: PersonChipPress by mutableStateOf(presses.getValue("chosen"))
    private var isDark: Boolean by mutableStateOf(true)
    private var plate: Color = Color.Unspecified

    @Test
    fun `the initial of a person is read over its ground, chosen or not`() {
        renderGrid()

        listOf(true, false).forEach { dark: Boolean ->
            presses.forEach { [name: String, shown: PersonChipPress] ->
                isDark = dark
                press = shown
                composeRule.waitForIdle()

                val contrast: Float = contrastOfTheFirstInitial()

                assertTrue(contrast >= LEAST_CONTRAST, "$name, dark=$dark: $contrast")
            }
        }
    }

    private fun contrastOfTheFirstInitial(): Float {
        val pixels: PixelMap = composeRule.onNodeWithTag(GRID).captureToImage().toPixelMap()
        val density: Float = composeRule.density.density
        val centerX: Int = ((INITIAL_LEFT_DP + INITIAL_SIZE_DP / 2) * density).roundToInt()
        val centerY: Int = pixels.height / 2
        val reach: Int = (GLYPH_REACH_DP * density).roundToInt()
        val ground: Color = pixels[((INITIAL_LEFT_DP + 2) * density).roundToInt(), centerY]
        assertEquals(plate, ground)
        return (centerY - reach..centerY + reach).maxOf { y: Int ->
            (centerX - reach..centerX + reach).maxOf { x: Int -> contrast(pixels[x, y], ground) }
        }
    }

    private fun contrast(one: Color, other: Color): Float {
        val [darker: Float, lighter: Float] = listOf(one.luminance(), other.luminance()).sorted()
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private fun renderGrid() {
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                plate = LocalEmmColors.current.surface2
                Box(modifier = Modifier.testTag(GRID)) {
                    PersonChipGrid(
                        fit = ChipGridFit(listOf("Ana"), rowHeight = 0, hasDrawings = true),
                        rowGap = 0.dp,
                        press = press,
                        onPick = {},
                        onOther = {},
                    )
                }
            }
        }
    }
}

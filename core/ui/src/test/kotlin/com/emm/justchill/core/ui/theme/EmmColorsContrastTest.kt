package com.emm.justchill.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.DECIMALS_ALPHA
import com.emm.justchill.core.ui.atoms.color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EmmColorsContrastTest {

    private val palettes: Map<String, EmmColors> = mapOf(
        "light" to emmLightColors,
        "dark" to emmDarkColors,
    )

    @Test
    fun `every readable token clears 4 dot 5 to 1 on every ground`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            readableTokens(colors).forEach { (name: String, token: Color) ->
                assertClearsOnEveryGround(TEXT_MINIMUM_RATIO, token, colors, "$theme $name")
            }
        }
    }

    @Test
    fun `every hue's ink clears 4 dot 5 to 1 on each ground it is drawn on`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            hues(colors).forEach { (name: String, hue: TagHue) ->
                assertClears(TEXT_MINIMUM_RATIO, hue.ink, hue.ground, "$theme $name ink on its ground")
                assertClearsOnEveryGround(TEXT_MINIMUM_RATIO, hue.ink, colors, "$theme $name ink")
            }
        }
    }

    @Test
    fun `borderFocus clears the 3 to 1 of an outline on every ground`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            assertClearsOnEveryGround(NON_TEXT_MINIMUM_RATIO, colors.borderFocus, colors, "$theme borderFocus")
        }
    }

    @Test
    fun `the dotted limit clears 3 to 1 over the area under the month line`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            val area: Color = colors.accentArea.compositeOver(colors.bg)

            assertClears(NON_TEXT_MINIMUM_RATIO, colors.borderFocus, area, "$theme borderFocus on accentArea")
        }
    }

    @Test
    fun `what is chosen reads at 4 dot 5 to 1`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            assertClears(TEXT_MINIMUM_RATIO, colors.bg, colors.textPrimary, "$theme bg on textPrimary")
        }
    }

    @Test
    fun `what sits on the accent clears 4 dot 5 to 1`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            assertClears(TEXT_MINIMUM_RATIO, colors.onAccent, colors.accent, "$theme onAccent on accent")
        }
    }

    @Test
    fun `the month line clears 4 dot 5 to 1 over the area under it`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            val area: Color = colors.accentArea.compositeOver(colors.bg)

            assertClears(TEXT_MINIMUM_RATIO, colors.accentInk, area, "$theme accentInk on accentArea")
        }
    }

    @Test
    fun `the amount being typed clears 4 dot 5 to 1 on its ground`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            val ground: Color = colors.typedGround.compositeOver(colors.bg)

            assertClears(TEXT_MINIMUM_RATIO, colors.typedInk, ground, "$theme typedInk on typedGround")
        }
    }

    @Test
    fun `what surrounds the amount being typed clears 4 dot 5 to 1 on its ground`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            val ground: Color = colors.typedGround.compositeOver(colors.bg)

            assertClears(TEXT_MINIMUM_RATIO, colors.typedCurrencyInk, ground, "$theme typedCurrencyInk")
            assertClears(TEXT_MINIMUM_RATIO, colors.textSecondary, ground, "$theme textSecondary on typedGround")
        }
    }

    @Test
    fun `the ground of the amount being typed is painted where a palette says so`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            assertEquals(colors.isTypedGroundPainted, colors.typedGround.alpha > 0f, theme)
        }
    }

    @Test
    fun `a notice block reads at 4 dot 5 to 1 on the ground of its status`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            val blocks: List<Pair<Color, Color>> =
                listOf(colors.warning to colors.warningGround, colors.danger to colors.dangerGround)
            blocks.forEach { (status: Color, ground: Color) ->
                listOf(status, colors.textPrimary, colors.textSecondary).forEach { ink: Color ->
                    assertClears(TEXT_MINIMUM_RATIO, ink, ground, "$theme $ink on $ground")
                }
            }
        }
    }

    @Test
    fun `the deemphasised decimals of a hero amount clear the 3 to 1 of large text`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            AmountTone.entries.forEach { tone: AmountTone ->
                listOf("bg" to colors.bg, "surface1" to colors.surface1).forEach { (ground: String, fill: Color) ->
                    val decimals: Color = tone.color(colors).copy(alpha = DECIMALS_ALPHA).compositeOver(fill)

                    assertClears(NON_TEXT_MINIMUM_RATIO, decimals, fill, "$theme $tone decimals on $ground")
                }
            }
        }
    }

    private fun readableTokens(colors: EmmColors): Map<String, Color> = mapOf(
        "textPrimary" to colors.textPrimary,
        "textSecondary" to colors.textSecondary,
        "success" to colors.success,
        "warning" to colors.warning,
        "danger" to colors.danger,
        "accentInk" to colors.accentInk,
    )

    private fun hues(colors: EmmColors): Map<String, TagHue> = mapOf(
        "orange" to colors.orange,
        "green" to colors.green,
        "blue" to colors.blue,
        "teal" to colors.teal,
        "purple" to colors.purple,
        "red" to colors.red,
        "pink" to colors.pink,
        "yellow" to colors.yellow,
        "brown" to colors.brown,
        "gray" to colors.gray,
    )

    private fun assertClearsOnEveryGround(minimumRatio: Double, token: Color, colors: EmmColors, name: String) {
        assertClears(minimumRatio, token, colors.bg, "$name on bg")
        assertClears(minimumRatio, token, colors.surface1, "$name on surface1")
        assertClears(minimumRatio, token, colors.surface2, "$name on surface2")
    }

    private fun assertClears(minimumRatio: Double, foreground: Color, background: Color, pair: String) {
        val ratio: Double = contrastRatio(foreground, background)

        assertTrue(ratio >= minimumRatio, "$pair is $ratio, below $minimumRatio")
    }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val lighter: Float = maxOf(foreground.luminance(), background.luminance())
        val darker: Float = minOf(foreground.luminance(), background.luminance())

        return (lighter + LUMINANCE_OFFSET) / (darker + LUMINANCE_OFFSET)
    }

    private companion object {
        const val TEXT_MINIMUM_RATIO: Double = 4.5
        const val NON_TEXT_MINIMUM_RATIO: Double = 3.0
        const val LUMINANCE_OFFSET: Double = 0.05
    }
}

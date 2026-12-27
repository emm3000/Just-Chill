package com.emm.justchill.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.DECIMALS_ALPHA
import com.emm.justchill.core.ui.atoms.color
import kotlin.test.Test
import kotlin.test.assertTrue

class EmmColorsContrastTest {

    private val palettes: Map<String, EmmColors> = mapOf(
        "light" to emmLightColors,
        "dark" to emmDarkColors,
    )

    @Test
    fun `every readable token clears 4 dot 5 to 1 on the page and on surface1`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            readableTokens(colors).forEach { (name: String, token: Color) ->
                assertClears(TEXT_MINIMUM_RATIO, token, colors.bg, "$theme $name on bg")
                assertClears(TEXT_MINIMUM_RATIO, token, colors.surface1, "$theme $name on surface1")
            }
        }
    }

    @Test
    fun `every hue's ink clears 7 dot 7 to 1 on its own ground`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            hues(colors).forEach { (name: String, hue: TagHue) ->
                assertClears(INK_MINIMUM_RATIO, hue.ink, hue.ground, "$theme $name ink on its ground")
            }
        }
    }

    @Test
    fun `borderFocus clears 4 dot 4 to 1 on the page and 3 to 1 on surface1`() {
        palettes.forEach { (theme: String, colors: EmmColors) ->
            assertClears(FOCUS_MINIMUM_RATIO, colors.borderFocus, colors.bg, "$theme borderFocus on bg")
            assertClears(NON_TEXT_MINIMUM_RATIO, colors.borderFocus, colors.surface1, "$theme borderFocus on surface1")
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
        "textTertiary" to colors.textTertiary,
        "success" to colors.success,
        "warning" to colors.warning,
        "danger" to colors.danger,
        "info" to colors.info,
        "accent" to colors.accent,
    )

    private fun hues(colors: EmmColors): Map<String, TagHue> = mapOf(
        "slate" to colors.slate,
        "sage" to colors.sage,
        "terracotta" to colors.terracotta,
        "mauve" to colors.mauve,
        "ochre" to colors.ochre,
        "graphite" to colors.graphite,
    )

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
        const val INK_MINIMUM_RATIO: Double = 7.7
        const val FOCUS_MINIMUM_RATIO: Double = 4.4
        const val NON_TEXT_MINIMUM_RATIO: Double = 3.0
        const val LUMINANCE_OFFSET: Double = 0.05
    }
}

package com.emm.justchill.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private const val TABULAR_FIGURES: String = "tnum"

private val HERO_TRACKING: TextUnit = (-0.01).em

@Immutable
data class EmmType(
    val amountTyped: TextStyle,
    val amountHero: TextStyle,
    val amountM: TextStyle,
    val amountS: TextStyle,
    val headlineHero: TextStyle,
    val headlineL: TextStyle,
    val headlineM: TextStyle,
    val titleL: TextStyle,
    val titleM: TextStyle,
    val bodyL: TextStyle,
    val bodyM: TextStyle,
    val action: TextStyle,
    val labelL: TextStyle,
    val labelM: TextStyle,
    val caption: TextStyle,
)

internal val emmType: EmmType = EmmType(
    amountTyped = role(GabaritoFontFamily, FontWeight.W800, size = 88, line = 88).copy(letterSpacing = HERO_TRACKING),
    amountHero = role(GabaritoFontFamily, FontWeight.W800, size = 64, line = 66).copy(letterSpacing = HERO_TRACKING),
    amountM = role(GabaritoFontFamily, FontWeight.W700, size = 18, line = 22),
    amountS = role(GabaritoFontFamily, FontWeight.W700, size = 14, line = 18),
    headlineHero = role(GabaritoFontFamily, FontWeight.W800, size = 46, line = 46)
        .copy(letterSpacing = HERO_TRACKING),
    headlineL = role(GabaritoFontFamily, FontWeight.W700, size = 30, line = 34),
    headlineM = role(GabaritoFontFamily, FontWeight.W700, size = 24, line = 28),
    titleL = role(GabaritoFontFamily, FontWeight.W700, size = 22, line = 26),
    titleM = role(FigtreeFontFamily, FontWeight.W700, size = 16, line = 21),
    bodyL = role(FigtreeFontFamily, FontWeight.W500, size = 16, line = 22),
    bodyM = role(FigtreeFontFamily, FontWeight.W500, size = 14, line = 19),
    action = role(GabaritoFontFamily, FontWeight.W700, size = 20, line = 24),
    labelL = role(FigtreeFontFamily, FontWeight.W700, size = 15, line = 18),
    labelM = role(FigtreeFontFamily, FontWeight.W700, size = 13, line = 16),
    caption = role(FigtreeFontFamily, FontWeight.W700, size = 12, line = 15),
)

private fun role(family: FontFamily, weight: FontWeight, size: Int, line: Int): TextStyle = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = 0.sp,
    fontFeatureSettings = TABULAR_FIGURES,
)

val LocalEmmType = staticCompositionLocalOf<EmmType> {
    error("EmmType not provided. Wrap your composable in EmmTheme.")
}

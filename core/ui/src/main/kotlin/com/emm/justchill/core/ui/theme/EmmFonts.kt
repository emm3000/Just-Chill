package com.emm.justchill.core.ui.theme

import androidx.annotation.FontRes
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.emm.justchill.core.ui.R

val GabaritoFontFamily: FontFamily = FontFamily(
    variableFont(R.font.gabarito, FontWeight.W700),
    variableFont(R.font.gabarito, FontWeight.W800),
)

val FigtreeFontFamily: FontFamily = FontFamily(
    variableFont(R.font.figtree, FontWeight.W400),
    variableFont(R.font.figtree, FontWeight.W500),
    variableFont(R.font.figtree, FontWeight.W600),
    variableFont(R.font.figtree, FontWeight.W700),
)

@OptIn(ExperimentalTextApi::class)
private fun variableFont(@FontRes file: Int, weight: FontWeight): Font = Font(
    resId = file,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

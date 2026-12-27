package com.emm.justchill.core.ui.category

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.TagHue

fun EmmColors.resolvedColor(colorId: String?): Color = resolvedHue(colorId).ink

fun EmmColors.resolvedHue(colorId: String?): TagHue = when (colorId) {
    "blue" -> slate
    "green", "teal" -> sage
    "red", "brown" -> terracotta
    "purple", "pink" -> mauve
    "orange", "yellow" -> ochre
    else -> graphite
}

val SelectableCategory.resolvedIcon: ImageVector
    get() = AppIconCatalog.findById(iconId).icon

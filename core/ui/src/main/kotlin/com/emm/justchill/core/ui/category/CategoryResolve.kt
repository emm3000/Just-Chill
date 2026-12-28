package com.emm.justchill.core.ui.category

import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.TagHue

fun EmmColors.resolvedHue(colorId: String?): TagHue = when (colorId) {
    "orange" -> orange
    "green" -> green
    "blue" -> blue
    "teal" -> teal
    "purple" -> purple
    "red" -> red
    "pink" -> pink
    "yellow" -> yellow
    "brown" -> brown
    else -> gray
}

val SelectableCategory.resolvedIcon: ImageVector
    get() = AppIconCatalog.findById(iconId).icon

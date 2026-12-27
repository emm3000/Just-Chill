package com.emm.justchill.core.ui.category

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QuestionMark
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.presentation.category.CategoryUi
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.theme.EmmColors

fun EmmColors.resolvedColor(colorId: String?): Color = when (colorId) {
    "blue" -> slate.ink
    "green", "teal" -> sage.ink
    "red", "brown" -> terracotta.ink
    "purple", "pink" -> mauve.ink
    "orange", "yellow" -> ochre.ink
    else -> graphite.ink
}

val CategoryUi.resolvedIcon: ImageVector
    get() = iconId?.let(AppIconCatalog::findById)?.icon ?: Icons.Rounded.QuestionMark

val SelectableCategory.resolvedIcon: ImageVector
    get() = AppIconCatalog.findById(iconId).icon

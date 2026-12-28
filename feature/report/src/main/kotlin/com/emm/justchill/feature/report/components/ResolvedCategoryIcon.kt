package com.emm.justchill.feature.report.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.ui.category.icon

internal fun resolvedCategoryIcon(iconId: String?): ImageVector =
    iconId?.let { id: String -> AppIconCatalog.findById(id).icon } ?: Icons.Rounded.Category

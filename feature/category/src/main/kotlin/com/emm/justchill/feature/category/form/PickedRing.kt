package com.emm.justchill.feature.category.form

import androidx.compose.ui.graphics.Color
import com.emm.justchill.core.ui.theme.EmmColors

internal fun EmmColors.pickedRing(isSelected: Boolean, isFocused: Boolean): Color = when {
    isFocused -> accentInk
    isSelected -> textPrimary
    else -> Color.Transparent
}

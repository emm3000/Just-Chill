package com.emm.justchill.feature.report.components

import androidx.compose.ui.graphics.Color
import com.emm.justchill.core.ui.theme.EmmColors

internal fun EmmColors.chartBar(isCurrentMonth: Boolean): Color = if (isCurrentMonth) accentInk else borderFocus

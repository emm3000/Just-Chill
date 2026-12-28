package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.report.MonthTiming

internal enum class BarTone {
    CurrentMonth,
    ShownMonth,
    OtherMonth,
    Income,
}

internal val MonthTiming.barTone: BarTone
    get() = when (this) {
        MonthTiming.Current -> BarTone.CurrentMonth
        MonthTiming.Closed, MonthTiming.Ahead -> BarTone.ShownMonth
    }

@Composable
internal fun Modifier.barFill(tone: BarTone, shape: Shape): Modifier {
    val colors: EmmColors = LocalEmmColors.current

    return when (tone) {
        BarTone.CurrentMonth -> background(colors.accent, shape)
            .border(width = LocalEmmSpacing.current.hairline * 2, color = colors.accentInk, shape = shape)

        BarTone.ShownMonth -> background(colors.textPrimary, shape)

        BarTone.OtherMonth -> background(colors.borderFocus, shape)

        BarTone.Income -> background(colors.success, shape)
    }
}

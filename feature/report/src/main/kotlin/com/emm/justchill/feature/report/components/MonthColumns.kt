package com.emm.justchill.feature.report.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.report.spokenText

private val MonthBarWidth: Dp = 46.dp

@Composable
internal fun MonthColumns(bars: List<MonthBar>) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val plotHeight: Dp = spacing.s16 * 2

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.s1),
        modifier = Modifier
            .fillMaxWidth()
            .limitAcrossColumns(bars = bars, plotHeight = plotHeight, columnGap = spacing.s1),
    ) {
        bars.forEach { bar: MonthBar ->
            MonthColumn(bar = bar, plotHeight = plotHeight, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun MonthColumn(bar: MonthBar, plotHeight: Dp, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2),
        modifier = modifier.clearAndSetSemantics { contentDescription = bar.month.spokenText },
    ) {
        Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.height(plotHeight)) {
            Box(
                modifier = Modifier
                    .widthIn(max = MonthBarWidth)
                    .fillMaxWidth()
                    .fillMaxHeight(bar.fraction)
                    .barFill(bar.tone, LocalEmmRadii.current.rM),
            )
        }
        Text(
            text = bar.label,
            style = LocalEmmType.current.labelM,
            color = if (bar.isShownMonth) colors.textPrimary else colors.textSecondary,
            textAlign = TextAlign.Center,
            softWrap = false,
        )
    }
}

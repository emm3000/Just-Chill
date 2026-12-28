package com.emm.justchill.feature.report.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.report.spokenText
import com.emm.justchill.feature.report.unsignedFormatted

@Composable
internal fun MonthRows(bars: List<MonthBar>) {
    Column(
        verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s3),
        modifier = Modifier.fillMaxWidth(),
    ) {
        bars.forEach { bar: MonthBar -> MonthRow(bar) }
    }
}

@Composable
private fun MonthRow(bar: MonthBar) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current
    val ink: Color = if (bar.isShownMonth) colors.textPrimary else colors.textSecondary

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.s1),
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = bar.month.spokenText },
    ) {
        FlowRow(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(text = bar.month.month.monthLabel(), style = type.labelM, color = ink)
            Text(text = bar.month.spend.unsignedFormatted(), style = type.labelM, color = ink, softWrap = false)
        }
        Box(modifier = Modifier.fillMaxWidth().height(spacing.s2).limitAcrossRow(bar.limitFraction)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(bar.fraction)
                    .fillMaxHeight()
                    .barFill(bar.tone, LocalEmmRadii.current.rXS),
            )
        }
    }
}

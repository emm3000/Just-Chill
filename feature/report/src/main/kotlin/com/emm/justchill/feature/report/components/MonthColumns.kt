package com.emm.justchill.feature.report.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.report.MonthlyBarItem

internal val TallestBarHeight: Dp = 120.dp

@Composable
internal fun MonthColumns(
    items: List<MonthlyBarItem>,
    spokenText: (MonthlyBarItem) -> String,
    modifier: Modifier = Modifier,
    bars: @Composable (index: Int, item: MonthlyBarItem) -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.s2),
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.fillMaxWidth(),
    ) {
        items.forEachIndexed { index, item ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.s1),
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics { contentDescription = spokenText(item) },
            ) {
                bars(index, item)
                MonthName(item = item)
            }
        }
    }
}

@Composable
internal fun MonthName(item: MonthlyBarItem) {
    val colors: EmmColors = LocalEmmColors.current

    Text(
        text = item.monthShortLabel,
        style = LocalEmmType.current.labelM,
        color = if (item.isCurrentMonth) colors.textPrimary else colors.textSecondary,
        fontWeight = if (item.isCurrentMonth) FontWeight.W600 else FontWeight.W400,
    )
}

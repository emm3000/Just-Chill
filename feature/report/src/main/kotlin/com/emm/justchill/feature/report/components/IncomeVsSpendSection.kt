package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.PropertyBlock
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.atoms.SectionLevel
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.report.MonthlyBarItem

@Composable
fun IncomeVsSpendSection(
    items: List<MonthlyBarItem>,
    averageIncomeFormatted: String,
    averageExpenseFormatted: String,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(title = "Entró vs salió")
        BarLegend(modifier = Modifier.padding(horizontal = spacing.s4))
        MonthColumns(
            items = items,
            spokenText = MonthlyBarItem::spokenIncomeAndSpend,
            modifier = Modifier.padding(horizontal = spacing.s4, vertical = spacing.s3),
        ) { index, item ->
            IncomeAndSpendBars(index = index, item = item)
        }
        SectionHeader(title = "Promedio mensual", level = SectionLevel.Group)
        PropertyBlock {
            PropertyRow(icon = Icons.Outlined.ArrowDownward, label = "Entró") {
                PropertyValue(text = averageIncomeFormatted, tone = AmountTone.Pos)
            }
            PropertyRow(icon = Icons.Outlined.ArrowUpward, label = "Salió") {
                PropertyValue(text = averageExpenseFormatted)
            }
        }
    }
}

@Composable
private fun IncomeAndSpendBars(index: Int, item: MonthlyBarItem) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val incomeFraction: Float = animatedBarFraction(target = item.incomeFraction, index = index)
    val expenseFraction: Float = animatedBarFraction(target = item.expenseFraction, index = index)

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.s1),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .fillMaxWidth()
            .height(TallestBarHeight),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(TallestBarHeight * incomeFraction)
                .border(spacing.hairline, colors.hollowBarEdge(item.isCurrentMonth), LocalEmmRadii.current.rXS),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(TallestBarHeight * expenseFraction)
                .background(colors.chartBar(item.isCurrentMonth), LocalEmmRadii.current.rXS),
        )
    }
}

private fun EmmColors.hollowBarEdge(isCurrentMonth: Boolean): Color = if (isCurrentMonth) accentInk else textSecondary

@Composable
private fun BarLegend(modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val shape: RoundedCornerShape = LocalEmmRadii.current.rXS

    Row(horizontalArrangement = Arrangement.spacedBy(spacing.s4), modifier = modifier) {
        LegendEntry(label = "Entró") {
            Box(
                modifier = Modifier
                    .size(spacing.s3)
                    .border(spacing.hairline, colors.hollowBarEdge(isCurrentMonth = false), shape),
            )
        }
        LegendEntry(label = "Salió") {
            Box(
                modifier = Modifier
                    .size(spacing.s3)
                    .background(colors.chartBar(isCurrentMonth = false), shape),
            )
        }
    }
}

@Composable
private fun LegendEntry(label: String, swatch: @Composable () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        swatch()
        Text(text = label, style = LocalEmmType.current.labelM, color = LocalEmmColors.current.textSecondary)
    }
}

@PreviewAtom
@Composable
private fun IncomeVsSpendSectionPreview() {
    EmmTheme {
        IncomeVsSpendSection(
            items = previewMonthlyBars,
            averageIncomeFormatted = "S/\u00A03,080",
            averageExpenseFormatted = "S/\u00A01,388",
            modifier = Modifier.background(LocalEmmColors.current.bg),
        )
    }
}

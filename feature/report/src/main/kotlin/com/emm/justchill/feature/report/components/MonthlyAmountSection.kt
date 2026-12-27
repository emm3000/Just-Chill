package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import com.emm.justchill.core.ui.atoms.SectionHeader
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
fun MonthlyAmountSection(items: List<MonthlyBarItem>, type: TransactionType, modifier: Modifier = Modifier) {
    val title: String = when (type) {
        TransactionType.Income -> "Ingresos por mes"
        TransactionType.Spend -> "Gastos por mes"
    }
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val valueStyle: TextStyle = LocalEmmType.current.labelM
    val measurer: TextMeasurer = rememberTextMeasurer()

    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(title = title, amount = "en soles")
        BoxWithConstraints(modifier = Modifier.padding(horizontal = spacing.s4)) {
            val columnWidth: Dp = (maxWidth - spacing.s2 * (items.size - 1)) / items.size.coerceAtLeast(1)
            val widestValue: Int = items.maxOfOrNull { item ->
                measurer.measure(item.barValue(type), valueStyle).size.width
            } ?: 0
            val valuesFit: Boolean = with(LocalDensity.current) { widestValue.toDp() } <= columnWidth

            if (valuesFit) {
                MonthlyColumns(items = items, type = type)
            } else {
                MonthlyRows(items = items, type = type)
            }
        }
    }
}

@Composable
private fun MonthlyColumns(items: List<MonthlyBarItem>, type: TransactionType) {
    val colors: EmmColors = LocalEmmColors.current

    MonthColumns(items = items, spokenText = { item -> item.spokenAmount(type) }) { index, item ->
        val fraction: Float = animatedBarFraction(target = items.fractionOf(item, type), index = index)
        Text(
            text = item.barValue(type),
            style = LocalEmmType.current.labelM,
            color = if (item.isCurrentMonth) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
            softWrap = false,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(TallestBarHeight * fraction)
                .background(colors.chartBar(item.isCurrentMonth), LocalEmmRadii.current.rXS),
        )
    }
}

@Composable
private fun MonthlyRows(items: List<MonthlyBarItem>, type: TransactionType) {
    BarRows(
        rows = items.map { item ->
            BarRow(
                spokenText = item.spokenAmount(type),
                fraction = items.fractionOf(item, type),
                amountText = item.amountFormatted(type),
                isCurrentMonth = item.isCurrentMonth,
                name = { MonthName(item = item) },
            )
        },
    )
}

private fun MonthlyBarItem.barValue(type: TransactionType): String = amountFormatted(type).removePrefix(CURRENCY_PREFIX)

private fun List<MonthlyBarItem>.fractionOf(item: MonthlyBarItem, type: TransactionType): Float {
    val tallest: Long = maxOf { it.amount(type) }
    return if (tallest == 0L) 0f else item.amount(type).toFloat() / tallest
}

@PreviewAtom
@Composable
private fun MonthlyAmountSectionPreview() {
    EmmTheme {
        MonthlyAmountSection(
            items = previewMonthlyBars,
            type = TransactionType.Spend,
            modifier = Modifier.background(LocalEmmColors.current.bg),
        )
    }
}

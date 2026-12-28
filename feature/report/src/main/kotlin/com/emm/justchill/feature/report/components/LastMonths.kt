package com.emm.justchill.feature.report.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.report.MonthReportUi
import com.emm.justchill.feature.report.MonthSpendUi
import com.emm.justchill.feature.report.barFraction
import com.emm.justchill.feature.report.lastMonthsTitle

@Composable
internal fun LastMonths(report: MonthReportUi) {
    val months: List<MonthSpendUi> = report.comparedMonths
    if (months.isEmpty()) return
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val largest: Money = months.map(MonthSpendUi::spend).maxBy(Money::cents)
    val bars: List<MonthBar> = months.map { lastMonth: MonthSpendUi ->
        MonthBar(
            month = lastMonth,
            fraction = barFraction(lastMonth.spend, largest),
            tone = if (lastMonth.month == report.month) report.timing.barTone else BarTone.OtherMonth,
        )
    }

    SectionTitle(report.lastMonthsTitle)
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().padding(start = spacing.s5, top = spacing.s1, end = spacing.s5),
    ) {
        val columnWidth: Dp = (maxWidth - spacing.s1 * (bars.size - 1)) / bars.size
        if (widestLabel(bars) <= columnWidth) MonthColumns(bars) else MonthRows(bars)
    }
}

@Composable
private fun widestLabel(bars: List<MonthBar>): Dp {
    val measurer: TextMeasurer = rememberTextMeasurer()
    val style: TextStyle = LocalEmmType.current.labelM
    val widest: Int = bars.maxOf { bar: MonthBar ->
        measurer.measure(text = bar.label, style = style, softWrap = false).size.width
    }
    return with(LocalDensity.current) { widest.toDp() }
}

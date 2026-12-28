package com.emm.justchill.feature.report.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.positiveMoneyFormatted
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.report.MonthReportUi
import com.emm.justchill.feature.report.ReportCopy
import com.emm.justchill.feature.report.barFraction
import com.emm.justchill.feature.report.unsignedFormatted

@Composable
internal fun IncomeAndSpendBars(report: MonthReportUi) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val largest: Money = maxOf(report.income, report.spend, compareBy(Money::cents))

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = Modifier.fillMaxWidth().padding(start = spacing.s5, top = spacing.s5, end = spacing.s5),
    ) {
        LabeledBar(
            label = ReportCopy.INCOME,
            amount = report.income.positiveMoneyFormatted(),
            amountTone = if (report.income.cents > 0L) AmountTone.Pos else AmountTone.Neutral,
            fraction = barFraction(report.income, largest),
            barTone = BarTone.Income,
        )
        LabeledBar(
            label = ReportCopy.SPEND,
            amount = report.spend.unsignedFormatted(),
            amountTone = AmountTone.Neutral,
            fraction = barFraction(report.spend, largest),
            barTone = report.timing.barTone,
        )
    }
}

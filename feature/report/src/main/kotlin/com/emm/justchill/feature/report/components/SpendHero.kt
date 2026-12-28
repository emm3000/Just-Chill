package com.emm.justchill.feature.report.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.report.MonthReportUi
import com.emm.justchill.feature.report.differenceText
import com.emm.justchill.feature.report.spendLabel
import com.emm.justchill.feature.report.unsignedFormatted

@Composable
internal fun SpendHero(report: MonthReportUi) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { heading() }
            .padding(horizontal = spacing.s5),
    ) {
        Text(text = report.spendLabel, style = type.bodyL, color = colors.textPrimary)
        Text(
            text = report.spend.unsignedFormatted(),
            style = type.amountHero,
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = type.amountM.fontSize,
                maxFontSize = type.amountHero.fontSize,
            ),
        )
        report.differenceText?.let { text: String ->
            Text(text = text, style = type.bodyL, color = colors.textSecondary)
        }
    }
}

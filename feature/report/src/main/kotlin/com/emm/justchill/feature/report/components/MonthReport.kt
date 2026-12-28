package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import com.emm.justchill.core.ui.atoms.Block
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.report.CategorySpendUi
import com.emm.justchill.feature.report.MonthReportUi
import com.emm.justchill.feature.report.closingText
import com.emm.justchill.feature.report.differenceText
import com.emm.justchill.feature.report.emptyMonthHint
import com.emm.justchill.feature.report.emptyMonthTitle
import com.emm.justchill.feature.report.lastMonthsTitle
import com.emm.justchill.feature.report.spendLabel

@Composable
internal fun MonthReport(report: MonthReportUi, onCategoryClick: (CategorySpendUi) -> Unit) {
    Column {
        SpendHero(label = report.spendLabel, spend = report.spend, explanation = report.differenceText)
        if (report.hasMovements) {
            if (report.hasIncome) IncomeAndSpendBars(report)
            report.closingText?.let { text: String -> ClosingBlock(text) }
            CategorySpends(categories = report.categories, onCategoryClick = onCategoryClick)
        } else {
            EmptyMonth(report)
        }
        LastMonths(title = report.lastMonthsTitle, months = report.comparedMonths, timing = report.timing)
        AccountSpends(report.accounts)
    }
}

@Composable
private fun ClosingBlock(text: String) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Block(modifier = Modifier.padding(start = spacing.s5, top = spacing.s5, end = spacing.s5)) {
        Text(text = text, style = LocalEmmType.current.bodyL, color = LocalEmmColors.current.textPrimary)
    }
}

@Composable
private fun EmptyMonth(report: MonthReportUi) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current

    Column(modifier = Modifier.padding(start = spacing.s5, top = spacing.s8, end = spacing.s5)) {
        Text(
            text = report.emptyMonthTitle,
            style = type.headlineM.copy(lineBreak = LineBreak.Heading),
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = report.emptyMonthHint,
            style = type.bodyL,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = spacing.s2),
        )
    }
}

@PreviewAtom
@Composable
private fun MonthReportPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            MonthReport(
                previewMonthReport,
                onCategoryClick = {},
            )
        }
    }
}

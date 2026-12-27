package com.emm.justchill.feature.report.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.atoms.Callout
import com.emm.justchill.core.ui.atoms.CalloutTone
import com.emm.justchill.core.ui.atoms.FilledCta
import com.emm.justchill.core.ui.atoms.OutlinedCta
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.report.ReportCopy
import com.emm.justchill.feature.report.ReportIntent
import com.emm.justchill.feature.report.ReportUiState

@Composable
internal fun MonthContent(
    state: ReportUiState,
    onIntent: (ReportIntent) -> Unit,
    onAddTransaction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s4), modifier = modifier) {
        MonthSteps(
            isCurrentMonth = state.isCurrentMonth,
            onPrevious = { onIntent(ReportIntent.PreviousMonth) },
            onNext = { onIntent(ReportIntent.NextMonth) },
            onToday = { onIntent(ReportIntent.JumpToCurrent) },
        )
        if (state.isLoaded) {
            LoadedMonth(state = state, onIntent = onIntent, onAddTransaction = onAddTransaction)
        }
    }
}

@Composable
private fun LoadedMonth(state: ReportUiState, onIntent: (ReportIntent) -> Unit, onAddTransaction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s4)) {
        Callout(
            icon = sentenceIcon(state),
            text = sentenceWithStrongTotal(state),
            tone = CalloutTone.Terracotta,
            modifier = Modifier.padding(horizontal = LocalEmmSpacing.current.s4),
        )

        if (state.isMonthEmpty) {
            EmptyHint(text = "Anota un gasto o ingreso para empezar a ver tu reporte de este mes.")
        } else {
            MonthOfOneType(state = state, onIntent = onIntent, onAddTransaction = onAddTransaction)
        }
    }
}

@Composable
private fun MonthOfOneType(state: ReportUiState, onIntent: (ReportIntent) -> Unit, onAddTransaction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s4)) {
        ToggleIncomeExpense(
            selected = state.selectedType,
            onSelect = { type -> onIntent(ReportIntent.SelectType(type)) },
            modifier = Modifier.padding(horizontal = LocalEmmSpacing.current.s4),
        )

        if (state.isEmpty) {
            EmptyType(type = state.selectedType, onAddTransaction = onAddTransaction)
        } else {
            MonthFigures(state = state, onShare = { onIntent(ReportIntent.ShareReport) })
        }
    }
}

private fun sentenceIcon(state: ReportUiState): ImageVector {
    val direction: ImageVector? = if (state.isEmpty) null else comparisonIcon(state.comparisonDirectionUp)
    return direction ?: Icons.Outlined.CalendarMonth
}

private fun sentenceWithStrongTotal(state: ReportUiState): AnnotatedString = buildAnnotatedString {
    val sentence: String = state.sentence
    val totalStart: Int = sentence.indexOf(state.totalFormatted)
    append(sentence)
    if (totalStart >= 0) {
        addStyle(
            style = SpanStyle(fontWeight = FontWeight.W600),
            start = totalStart,
            end = totalStart + state.totalFormatted.length,
        )
    }
}

@Composable
private fun MonthFigures(state: ReportUiState, onShare: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val colors: EmmColors = LocalEmmColors.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.s6)) {
        if (state.trends.monthlyBars.any { month -> month.amount(state.selectedType) > 0L }) {
            MonthlyAmountSection(items = state.trends.monthlyBars, type = state.selectedType)
        }
        CategorySection(shares = state.shares)
        MonthTotalsSection(state = state)
        OutlinedCta(
            label = ReportCopy.SHARE,
            onClick = onShare,
            modifier = Modifier.padding(horizontal = spacing.s4),
            leading = {
                Icon(
                    imageVector = Icons.Outlined.IosShare,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(spacing.s5),
                )
            },
        )
    }
}

@Composable
private fun EmptyType(type: TransactionType, onAddTransaction: () -> Unit) {
    val actionLabel: String = when (type) {
        TransactionType.Income -> "Anotar ingreso"
        TransactionType.Spend -> "Anotar gasto"
    }

    Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s4)) {
        EmptyHint(text = "Anota el primero y vuelve al final del mes")
        FilledCta(
            label = actionLabel,
            onClick = onAddTransaction,
            modifier = Modifier.padding(horizontal = LocalEmmSpacing.current.s4),
        )
    }
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text = text,
        style = LocalEmmType.current.bodyM,
        color = LocalEmmColors.current.textSecondary,
        modifier = Modifier.padding(horizontal = LocalEmmSpacing.current.s4),
    )
}

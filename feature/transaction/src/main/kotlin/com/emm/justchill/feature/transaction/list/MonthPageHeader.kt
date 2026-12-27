package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.format.positiveMoneyFormatted
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.PageHeader
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun MonthPageHeader(
    state: SeeTransactionsUiState,
    onIntent: (SeeTransactionsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pickMonth = LabeledAction(
        label = "Cambiar de mes",
        onClick = { onIntent(SeeTransactionsIntent.ScreenChromeIntent.OnMonthPickerRequested) },
    )

    Column(modifier = modifier) {
        PageHeader(
            title = state.monthTitle,
            hasCover = true,
            icon = Icons.Outlined.CalendarMonth,
            titleAction = pickMonth.takeIf { state.canChangeMonth },
            column = LocalEmmSpacing.current.s6,
            actions = { SearchAndFilterActions(state.isCategoryOrAmountFilterActive, onIntent) },
        )
        state.shownSummary?.let { summary: MonthSummaryUi -> MonthProperties(summary) }
    }
}

@Composable
private fun MonthProperties(summary: MonthSummaryUi) {
    val column: Dp = LocalEmmSpacing.current.s6

    Column {
        PropertyRow(icon = Icons.Outlined.ArrowUpward, label = "Gastado", column = column) {
            PropertyValue(text = formatNeutral(summary.spend.format()))
        }
        PropertyRow(icon = Icons.Outlined.ArrowDownward, label = "Entró", column = column) {
            PropertyValue(text = formatNeutral(summary.income.format()))
        }
        PropertyRow(icon = Icons.Outlined.DragHandle, label = "Neto", column = column) {
            PropertyValue(text = summary.net.positiveMoneyFormatted(), tone = balanceTone(summary.net))
        }
    }
}

internal fun balanceTone(net: Money): AmountTone = if (net.cents > 0L) AmountTone.Pos else AmountTone.Neutral

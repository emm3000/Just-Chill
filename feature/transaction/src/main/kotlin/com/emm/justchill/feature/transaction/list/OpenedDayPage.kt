package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.transaction.TransactionUi
import com.emm.justchill.core.ui.atoms.PropertyBlock
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.transaction.TransactionRow

@Composable
internal fun OpenedDayPage(
    state: SeeTransactionsUiState,
    day: CalendarDay,
    onBack: () -> Unit,
    onItemClick: (String) -> Unit,
) {
    OpenedGroupPage(
        state = state,
        title = if (state.isFilterActive) day.movements.fullDateLabel else day.movements.primaryLabel,
        onBack = onBack,
        totals = { DayTotals(day) },
    ) {
        items(
            items = day.movements.transactions,
            key = TransactionUi::transactionId,
            contentType = { "transaction" },
        ) { tx: TransactionUi ->
            TransactionRow(tx = tx, onClick = { onItemClick(tx.transactionId) })
        }
    }
}

@Composable
private fun DayTotals(day: CalendarDay) {
    val column: Dp = LocalEmmSpacing.current.s6

    PropertyBlock {
        day.spend?.let { spend: Money ->
            PropertyRow(icon = Icons.Outlined.ArrowUpward, label = "Gastado", column = column) {
                PropertyValue(text = formatNeutral(spend.format()))
            }
        }
        day.income?.let { income: Money ->
            PropertyRow(icon = Icons.Outlined.ArrowDownward, label = "Entró", column = column) {
                PropertyValue(text = formatNeutral(income.format()))
            }
        }
    }
}

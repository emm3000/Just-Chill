package com.emm.justchill.feature.home.components

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.CategoryTile
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.feature.home.DayTransactionUi
import com.emm.justchill.feature.home.MonthDayUi
import kotlinx.datetime.LocalDate

private const val ITEMS_OVER_THE_DAYS: Int = 1

internal fun LazyListScope.dayItems(days: List<MonthDayUi>, onOpenTransaction: (TransactionId) -> Unit) {
    days.forEach { day: MonthDayUi ->
        item(key = "day-${day.date}", contentType = "day") {
            SectionTitle(title = day.title, total = day.spend?.let { spend: Money -> formatNeutral(spend.format()) })
        }
        items(
            items = day.transactions,
            key = { transaction: DayTransactionUi -> transaction.transactionId.value },
            contentType = { "transaction" },
        ) { transaction: DayTransactionUi ->
            DayTransactionRow(
                transaction = transaction,
                onOpen = { onOpenTransaction(transaction.transactionId) },
            )
        }
    }
}

internal fun List<MonthDayUi>.itemIndexOf(date: LocalDate): Int =
    ITEMS_OVER_THE_DAYS + takeWhile { day: MonthDayUi -> day.date != date }
        .sumOf { day: MonthDayUi -> 1 + day.transactions.size }

@Composable
private fun DayTransactionRow(transaction: DayTransactionUi, onOpen: () -> Unit) {
    ListRow(
        title = transaction.title,
        secondLine = transaction.detail,
        end = RowEnd.Amount(
            text = transaction.amountText,
            tone = when (transaction.type) {
                TransactionType.Income -> AmountTone.Pos
                TransactionType.Spend -> AmountTone.Neutral
            },
            spokenText = transaction.spokenAmount,
        ),
        lead = { CategoryTile(icon = transaction.icon.icon, colorId = transaction.colorId) },
        action = LabeledAction(label = "Ver el movimiento", onClick = onOpen),
    )
}

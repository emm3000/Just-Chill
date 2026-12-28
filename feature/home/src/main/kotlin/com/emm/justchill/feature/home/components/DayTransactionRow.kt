package com.emm.justchill.feature.home.components

import androidx.compose.runtime.Composable
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.CategoryTile
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.feature.home.DayTransactionUi

@Composable
internal fun DayTransactionRow(transaction: DayTransactionUi, onOpen: () -> Unit, isDetailWhole: Boolean = false) {
    ListRow(
        title = transaction.title,
        secondLine = transaction.detail,
        isSecondLineWhole = isDetailWhole,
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

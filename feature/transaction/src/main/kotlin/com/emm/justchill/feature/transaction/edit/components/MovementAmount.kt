package com.emm.justchill.feature.transaction.edit.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.editor.EditedAmount
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.MovementFigure

@Composable
internal fun MovementAmount(amount: Money, type: TransactionType, onClick: () -> Unit, modifier: Modifier = Modifier) {
    EditedAmount(onClick = onClick, modifier = modifier) { inTheRow: Modifier ->
        MovementFigure(amount = amount, type = type, modifier = inTheRow)
    }
}

@PreviewAtom
@Composable
private fun MovementAmountPreview() {
    EmmTheme { MovementAmount(amount = Money(cents = 1_800L), type = TransactionType.Spend, onClick = {}) }
}

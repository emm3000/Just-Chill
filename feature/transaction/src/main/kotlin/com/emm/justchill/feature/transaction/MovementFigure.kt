package com.emm.justchill.feature.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.presentation.format.positiveMoneyFormatted
import com.emm.justchill.core.ui.editor.AmountFigure
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun MovementFigure(amount: Money, type: TransactionType, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current

    AmountFigure(
        text = when (type) {
            TransactionType.Spend -> amount.balanceFormatted()
            TransactionType.Income -> amount.positiveMoneyFormatted()
        },
        ink = when (type) {
            TransactionType.Spend -> colors.textPrimary
            TransactionType.Income -> colors.success
        },
        modifier = modifier,
    )
}

@PreviewAtom
@Composable
private fun MovementFigurePreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            MovementFigure(amount = Money(cents = 1_800L), type = TransactionType.Spend)
            MovementFigure(amount = Money(cents = 1_800L), type = TransactionType.Income)
        }
    }
}

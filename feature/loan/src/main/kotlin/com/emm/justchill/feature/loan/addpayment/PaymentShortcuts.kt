package com.emm.justchill.feature.loan.addpayment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun PaymentShortcuts(
    balance: Money,
    half: Money,
    onWholeBalance: () -> Unit,
    onHalf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2), modifier = modifier) {
        EmmChip(
            label = "Todo, ${balance.balanceFormatted()}",
            onClick = onWholeBalance,
            modifier = Modifier.weight(1f, fill = false),
        )
        EmmChip(label = "La mitad", onClick = onHalf, spokenLabel = "La mitad, ${half.balanceFormatted()}")
    }
}

@PreviewAtom
@Composable
private fun PaymentShortcutsPreview() {
    val state: AddPaymentUiState = populatedAddPaymentState()

    EmmTheme {
        PaymentShortcuts(balance = state.balance, half = state.half, onWholeBalance = {}, onHalf = {})
    }
}

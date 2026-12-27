package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.presentation.format.centsToMoney
import com.emm.justchill.core.presentation.format.centsToSoles
import com.emm.justchill.core.presentation.format.positiveMoneyFormatted
import com.emm.justchill.core.ui.atoms.AmountHero
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private const val INTER_LINE_BOX_EM: Float = 1.22f

@Composable
internal fun CaptureAmount(
    amount: String,
    transactionType: TransactionType,
    showCaret: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val fullSize: TextUnit = LocalEmmType.current.amountHero.fontSize
    val description: String = remember(amount, transactionType) {
        spokenAmount(centsToMoney(amount), transactionType)
    }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = lineBoxOf(fullSize) + spacing.s6)
            .fillMaxHeight()
            .padding(horizontal = spacing.s4)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        AmountHero(
            value = centsToSoles(amount),
            size = fullSize,
            tone = when (transactionType) {
                TransactionType.Spend -> AmountTone.Neutral
                TransactionType.Income -> AmountTone.Pos
            },
            showCaret = showCaret,
        )
    }
}

@Composable
internal fun shortestAmountHeight(): Dp = lineBoxOf(LocalEmmType.current.amountHero.fontSize / 2)

@Composable
private fun lineBoxOf(fontSize: TextUnit): Dp = with(LocalDensity.current) { fontSize.toDp() } * INTER_LINE_BOX_EM

private fun spokenAmount(money: Money, transactionType: TransactionType): String = when (transactionType) {
    TransactionType.Spend -> "Gasto de ${money.balanceFormatted()}"
    TransactionType.Income -> "Ingreso de ${money.positiveMoneyFormatted()}"
}

@PreviewAtom
@Composable
private fun CaptureAmountPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            CaptureAmount(
                amount = "4820",
                transactionType = TransactionType.Spend,
                showCaret = true,
                modifier = Modifier.heightIn(max = shortestAmountHeight()),
            )
        }
    }
}

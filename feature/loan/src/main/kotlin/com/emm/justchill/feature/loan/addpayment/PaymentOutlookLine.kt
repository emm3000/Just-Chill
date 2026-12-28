package com.emm.justchill.feature.loan.addpayment

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.loan.PadLine

@Composable
internal fun PaymentOutlookLine(outlook: PaymentOutlook, direction: LoanDirection, modifier: Modifier = Modifier) {
    PadLine(
        text = outlook.textFor(direction),
        ink = LocalEmmColors.current.outlookInk(outlook),
        isAnnounced = outlook.stopsTheSave,
        modifier = modifier,
    )
}

private val PaymentOutlook.stopsTheSave: Boolean
    get() = when (this) {
        is PaymentOutlook.AboveBalance, PaymentOutlook.NothingLeft -> true
        PaymentOutlook.Unknown, PaymentOutlook.AskAmount, is PaymentOutlook.Leaves -> false
    }

private fun EmmColors.outlookInk(outlook: PaymentOutlook): Color = when (outlook) {
    PaymentOutlook.Unknown, PaymentOutlook.AskAmount -> textSecondary
    is PaymentOutlook.AboveBalance -> danger
    PaymentOutlook.NothingLeft, is PaymentOutlook.Leaves -> textPrimary
}

@PreviewAtom
@Composable
private fun PaymentOutlookLinePreview() {
    EmmTheme {
        PaymentOutlookLine(outlook = PaymentOutlook.Leaves(Money.Zero), direction = LoanDirection.Lent)
    }
}

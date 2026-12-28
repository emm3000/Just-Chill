package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.presentation.loan.PersonBalanceUi
import com.emm.justchill.core.presentation.loan.PersonRemainingTone
import com.emm.justchill.core.ui.atoms.PropertyBlock
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun PersonProperties(totals: PersonTotalsUi, modifier: Modifier = Modifier) {
    PropertyBlock(modifier = modifier) {
        PropertyRow(icon = Icons.Outlined.AccountBalanceWallet, label = "Te debe") {
            PropertyValue(text = totals.balance.remaining, tone = totals.balance.tone.amountTone())
        }
        if (totals.balance.isSettled) SettledStatusRow()
        PropertyRow(icon = Icons.Outlined.ArrowUpward, label = "Prestado") {
            PropertyValue(text = totals.principal)
        }
        if (totals.totalDueWithInterest != null) {
            PropertyRow(icon = Icons.Outlined.Calculate, label = "Total a pagar") {
                PropertyValue(text = totals.totalDueWithInterest)
            }
        }
        PropertyRow(icon = Icons.Outlined.ArrowDownward, label = "Pagado") {
            PropertyValue(text = totals.paidSoFar)
        }
    }
}

@PreviewAtom
@Composable
private fun PersonPropertiesPreview() {
    EmmTheme {
        PersonProperties(
            totals = PersonTotalsUi(
                balance = PersonBalanceUi(
                    personKey = "juan",
                    personName = "Juan",
                    remaining = "+S/\u00A0160.00",
                    isSettled = false,
                    tone = PersonRemainingTone.Positive,
                ),
                principal = "S/\u00A0300.00",
                totalDueWithInterest = "S/\u00A0310.00",
                paidSoFar = "S/\u00A0150.00",
                paymentRequest = "Me debes S/\u00A0160.00, ¿me yapeas?",
            ),
            modifier = Modifier.background(LocalEmmColors.current.bg),
        )
    }
}

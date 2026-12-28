package com.emm.justchill.feature.loan.personloans

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun LoanEventRow(event: LoanEventUi, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    ListRow(
        title = event.title,
        secondLine = event.secondLine,
        isSecondLineWhole = true,
        end = RowEnd.Amount(text = event.amount, spokenText = event.spokenAmount),
        lead = {
            IconPlate(icon = if (event.isMoneyReceived) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast)
        },
        action = LabeledAction(label = "Ver la deuda", onClick = onOpen),
        modifier = modifier,
    )
}

@PreviewAtom
@Composable
private fun LoanEventRowPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            LoanEventRow(
                event = LoanEventUi(
                    key = "payment-1",
                    loanId = "1",
                    title = "Te pagó",
                    secondLine = "Entradas al concierto · 20 dic",
                    amount = "−S/\u00A055.00",
                    spokenAmount = "S/\u00A055.00",
                    isMoneyReceived = true,
                ),
                onOpen = {},
            )
            LoanEventRow(
                event = LoanEventUi(
                    key = "loan-1",
                    loanId = "1",
                    title = "Entradas al concierto",
                    secondLine = "22 nov",
                    amount = "S/\u00A0180.00",
                    spokenAmount = "le prestaste S/\u00A0180.00",
                    isMoneyReceived = false,
                ),
                onOpen = {},
            )
        }
    }
}

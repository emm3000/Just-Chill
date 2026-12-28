package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.PropertyBlock
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun LoanProperties(summary: LoanSummaryUi, modifier: Modifier = Modifier) {
    val remainingTone: AmountTone = if (summary.isSettled) AmountTone.Mute else AmountTone.Neutral

    PropertyBlock(modifier = modifier) {
        if (summary.showsPerson) LoanProperty(Icons.Outlined.Person, "Persona", summary.personName)
        LoanProperty(
            Icons.Outlined.AccountBalanceWallet,
            summary.direction.owingLabel(),
            summary.remaining,
            remainingTone,
        )
        if (summary.isSettled) SettledStatusRow()
        LoanProperty(summary.direction.principalIcon(), "Prestado", summary.principal)
        LoanProperty(Icons.Outlined.Percent, "Interés", summary.interestPercentLabel)
        LoanProperty(Icons.Outlined.Calculate, "Total a pagar", summary.totalDue)
        LoanProperty(summary.direction.paymentIcon(), "Pagado", summary.paidSoFar)
        LoanProperty(Icons.Outlined.CalendarToday, "Fecha", summary.readableLentAt)
        if (summary.showsNote) LoanProperty(Icons.AutoMirrored.Outlined.Notes, "Nota", summary.note)
    }
}

private fun LoanDirection.owingLabel(): String = when (this) {
    LoanDirection.Lent -> "Te debe"
    LoanDirection.Borrowed -> "Le debes"
}

private fun LoanDirection.principalIcon(): ImageVector = when (this) {
    LoanDirection.Lent -> Icons.Outlined.ArrowUpward
    LoanDirection.Borrowed -> Icons.Outlined.ArrowDownward
}

private fun LoanDirection.paymentIcon(): ImageVector = when (this) {
    LoanDirection.Lent -> Icons.Outlined.ArrowDownward
    LoanDirection.Borrowed -> Icons.Outlined.ArrowUpward
}

@Composable
private fun LoanProperty(icon: ImageVector, label: String, value: String, tone: AmountTone = AmountTone.Neutral) {
    PropertyRow(icon = icon, label = label) { PropertyValue(text = value, tone = tone) }
}

private val previewSummary: LoanSummaryUi = LoanSummaryUi(
    personName = "Juan",
    principal = "S/\u00A01,200.00",
    interestPercentLabel = "5%",
    totalDue = "S/\u00A01,260.00",
    paidSoFar = "S/\u00A0300.00",
    remaining = "S/\u00A0960.00",
    remainingCents = 96_000L,
    readableLentAt = "12 de agosto de 2026",
    note = "Prestado para completar el pago del alquiler de agosto porque el banco demoró la transferencia",
    direction = LoanDirection.Lent,
)

@PreviewAtom
@Composable
private fun LoanPropertiesPreview() {
    EmmTheme {
        LoanProperties(summary = previewSummary, modifier = Modifier.background(LocalEmmColors.current.bg))
    }
}

@PreviewAtom
@Composable
private fun LoanPropertiesSettledPreview() {
    EmmTheme {
        LoanProperties(
            summary = previewSummary.copy(
                paidSoFar = "S/\u00A01,260.00",
                remaining = "S/\u00A00.00",
                remainingCents = 0L,
                note = "Para el arreglo del carro",
            ),
            modifier = Modifier.background(LocalEmmColors.current.bg),
        )
    }
}

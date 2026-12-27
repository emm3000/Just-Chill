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
        LoanProperty(Icons.Outlined.AccountBalanceWallet, "Te debe", summary.remaining, remainingTone)
        if (summary.isSettled) SettledStatusRow()
        LoanProperty(Icons.Outlined.ArrowUpward, "Prestado", summary.principal)
        LoanProperty(Icons.Outlined.Percent, "Interés", summary.interestPercentLabel)
        LoanProperty(Icons.Outlined.Calculate, "Total a pagar", summary.totalDue)
        LoanProperty(Icons.Outlined.ArrowDownward, "Pagado", summary.paidSoFar)
        LoanProperty(Icons.Outlined.CalendarToday, "Fecha", summary.readableLentAt)
        if (summary.showsNote) LoanProperty(Icons.AutoMirrored.Outlined.Notes, "Nota", summary.note)
    }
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

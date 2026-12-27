package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.atoms.EmmRowMenu
import com.emm.justchill.core.ui.atoms.EmmRowMenuGlyphSize
import com.emm.justchill.core.ui.atoms.Hairline
import com.emm.justchill.core.ui.preview.PreviewRedmi15CWidth
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.core.ui.theme.edgeGiveback

internal fun LazyListScope.loanPaymentItems(
    payments: List<LoanPaymentRowUi>,
    onEditClick: (String) -> Unit,
    onDeleteClick: (String) -> Unit,
) {
    if (payments.isEmpty()) {
        item {
            LoansEmptyMessage(
                icon = Icons.Outlined.Payments,
                title = "Sin abonos todavía",
                hint = "Los abonos que registres aparecen aquí",
            )
        }
        return
    }

    items(payments, key = { it.paymentId }) { payment ->
        LoanPaymentRow(
            payment = payment,
            onEditClick = { onEditClick(payment.paymentId) },
            onDeleteClick = { onDeleteClick(payment.paymentId) },
        )
    }
}

@Composable
private fun LoanPaymentRow(payment: LoanPaymentRowUi, onEditClick: () -> Unit, onDeleteClick: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.s1),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.s4, end = spacing.s4 - spacing.edgeGiveback(EmmRowMenuGlyphSize)),
        ) {
            LoanPaymentFacts(payment = payment, modifier = Modifier.weight(1f))
            EmmRowMenu(contentDescription = "Opciones del abono", onEdit = onEditClick, onDelete = onDeleteClick)
        }
        Hairline()
    }
}

@Composable
private fun LoanPaymentFacts(payment: LoanPaymentRowUi, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .padding(vertical = spacing.s3),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = payment.methodLabel,
                style = type.bodyL,
                color = colors.textPrimary,
                modifier = Modifier.padding(end = spacing.s3),
            )
            Text(text = payment.amount, style = type.amountM, color = colors.textPrimary)
        }
        Text(text = payment.readablePaidAt, style = type.bodyM, color = colors.textSecondary)
        if (payment.hasNote) {
            Text(
                text = payment.note,
                style = type.bodyM.copy(fontStyle = FontStyle.Italic),
                color = colors.textSecondary,
            )
        }
    }
}

private val PREVIEW_FRAME_HEIGHT: Dp = 240.dp

private val previewLoanPayments: List<LoanPaymentRowUi> = listOf(
    LoanPaymentRowUi(
        paymentId = "1",
        amount = "S/ 300.00",
        methodLabel = "Yape",
        readablePaidAt = "15 de agosto de 2026",
        note = "Primer abono",
    ),
    LoanPaymentRowUi(
        paymentId = "2",
        amount = "S/ 200.00",
        methodLabel = "Efectivo",
        readablePaidAt = "20 de agosto de 2026",
        note = "",
    ),
)

@Preview
@PreviewRedmi15CWidth
@Composable
private fun LoanPaymentItemsPreview() {
    EmmTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PREVIEW_FRAME_HEIGHT)
                .background(LocalEmmColors.current.bg),
        ) {
            LazyColumn { loanPaymentItems(payments = previewLoanPayments, onEditClick = {}, onDeleteClick = {}) }
        }
    }
}

@Preview
@PreviewRedmi15CWidth
@Composable
private fun LoanPaymentItemsEmptyPreview() {
    EmmTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PREVIEW_FRAME_HEIGHT)
                .background(LocalEmmColors.current.bg),
        ) {
            LazyColumn { loanPaymentItems(payments = emptyList(), onEditClick = {}, onDeleteClick = {}) }
        }
    }
}

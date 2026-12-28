package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.atoms.BackBtn
import com.emm.justchill.core.ui.atoms.CtaInteraction
import com.emm.justchill.core.ui.atoms.IconBtn
import com.emm.justchill.core.ui.atoms.IconBtnTone
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.atoms.PageHeader
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.atoms.StickyCTA
import com.emm.justchill.core.ui.navigation.rememberTapsWhenResumed
import com.emm.justchill.core.ui.preview.PreviewRedmi15C
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun LoanDetailScreen(
    state: LoanDetailUiState,
    onIntent: (LoanDetailIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val summary: LoanSummaryUi? = state.summary
    val onPageTap: (LoanDetailIntent) -> Unit = rememberTapsWhenResumed(onIntent)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        JcTopBar(
            title = "",
            left = { BackBtn(onClick = onBack) },
            right = {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.s2)) {
                    if (state.hasPaymentRequest) {
                        PaymentRequestBtn(
                            isEnabled = state.canSharePaymentRequest,
                            onClick = { onPageTap(LoanDetailIntent.OnPaymentRequestClick) },
                        )
                    }
                    IconBtn(
                        icon = Icons.Outlined.Edit,
                        onClick = { onPageTap(LoanDetailIntent.OnEditLoanClick) },
                        contentDescription = "Editar préstamo",
                    )
                    IconBtn(
                        icon = Icons.Outlined.Delete,
                        tone = IconBtnTone.Danger,
                        onClick = { onPageTap(LoanDetailIntent.OnDeleteLoanClick) },
                        contentDescription = "Eliminar préstamo",
                    )
                }
            },
        )

        if (state.isUnreadable) UnreadLoansCallout(unread = "este préstamo")

        if (summary != null) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = spacing.s6),
            ) {
                item {
                    PageHeader(title = summary.title, icon = Icons.Outlined.Handshake, iconHue = colors.blue)
                }
                if (state.isOutdated) {
                    item { OutdatedLoansCallout() }
                }
                item { LoanProperties(summary = summary, modifier = Modifier.padding(top = spacing.s2)) }
                item { SectionHeader(title = "Abonos", modifier = Modifier.padding(top = spacing.s6)) }
                loanPaymentItems(
                    payments = state.payments,
                    onEditClick = { paymentId ->
                        onPageTap(LoanDetailIntent.PaymentFormIntent.OnEditPaymentClick(paymentId))
                    },
                    onDeleteClick = { paymentId -> onPageTap(LoanDetailIntent.OnDeletePaymentClick(paymentId)) },
                )
            }

            StickyCTA(
                label = "Registrar abono",
                interaction = if (summary.isSettled) CtaInteraction.Disabled else CtaInteraction.Enabled,
                onClick = { onPageTap(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick) },
            )
        }
    }

    if (state.pendingDeleteLoan && summary != null) {
        DeleteLoanDialog(
            summary = summary,
            isDeleting = state.isDeletingLoan,
            onConfirm = { onIntent(LoanDetailIntent.OnDeleteLoanConfirm) },
            onDismiss = { onIntent(LoanDetailIntent.OnDeleteLoanDismiss) },
        )
    }

    val pendingDeletePayment = remember(state.payments, state.pendingDeletePaymentId) {
        state.payments.find { it.paymentId == state.pendingDeletePaymentId }
    }
    pendingDeletePayment?.let { payment ->
        DeleteLoanPaymentDialog(
            payment = payment,
            isDeleting = state.isDeletingPayment,
            onConfirm = { onIntent(LoanDetailIntent.OnDeletePaymentConfirm) },
            onDismiss = { onIntent(LoanDetailIntent.OnDeletePaymentDismiss) },
        )
    }

    state.payment?.let { form ->
        LoanPaymentSheet(form = form, onIntent = onIntent)
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun LoanDetailScreenPreview() {
    EmmTheme {
        LoanDetailScreen(
            state = LoanDetailUiState(
                summary = LoanSummaryUi(
                    personName = "Juan",
                    principal = "S/ 200.00",
                    interestPercentLabel = "5%",
                    totalDue = "S/ 210.00",
                    paidSoFar = "S/ 50.00",
                    remaining = "S/ 160.00",
                    remainingCents = 16_000L,
                    readableLentAt = "3 de julio de 2026",
                    note = "Para el arreglo del carro",
                    direction = LoanDirection.Lent,
                ),
                payments = listOf(
                    LoanPaymentRowUi(
                        paymentId = "1",
                        amount = "S/ 50.00",
                        methodLabel = "Efectivo",
                        readablePaidAt = "10 de julio de 2026",
                        note = "",
                    ),
                ),
            ),
            onIntent = {},
            onBack = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun LoanDetailScreenEmptyPreview() {
    EmmTheme {
        LoanDetailScreen(
            state = LoanDetailUiState(
                summary = LoanSummaryUi(
                    personName = "María",
                    principal = "S/ 100.00",
                    interestPercentLabel = "0%",
                    totalDue = "S/ 100.00",
                    paidSoFar = "S/ 0.00",
                    remaining = "S/ 100.00",
                    remainingCents = 10_000L,
                    readableLentAt = "1 de agosto de 2026",
                    note = "",
                    direction = LoanDirection.Lent,
                ),
            ),
            onIntent = {},
            onBack = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun LoanDetailScreenSettledPreview() {
    EmmTheme {
        LoanDetailScreen(
            state = LoanDetailUiState(
                summary = LoanSummaryUi(
                    personName = "Carlos",
                    principal = "S/ 300.00",
                    interestPercentLabel = "10%",
                    totalDue = "S/ 330.00",
                    paidSoFar = "S/ 330.00",
                    remaining = "S/ 0.00",
                    remainingCents = 0L,
                    readableLentAt = "2 de mayo de 2026",
                    note = "Devuelto completo",
                    direction = LoanDirection.Lent,
                ),
                payments = listOf(
                    LoanPaymentRowUi(
                        paymentId = "1",
                        amount = "S/ 330.00",
                        methodLabel = "Transferencia",
                        readablePaidAt = "12 de agosto de 2026",
                        note = "Yape",
                    ),
                ),
            ),
            onIntent = {},
            onBack = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun LoanDetailScreenUnreadPreview() {
    EmmTheme {
        LoanDetailScreen(
            state = LoanDetailUiState(),
            onIntent = {},
            onBack = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun LoanDetailScreenOverflowPreview() {
    EmmTheme {
        LoanDetailScreen(
            state = LoanDetailUiState(
                summary = LoanSummaryUi(
                    personName = "María Fernanda Rodríguez Quispe",
                    principal = "S/ 200.00",
                    interestPercentLabel = "5%",
                    totalDue = "S/ 210.00",
                    paidSoFar = "S/ 50.00",
                    remaining = "S/ 160.00",
                    remainingCents = 16_000L,
                    readableLentAt = "3 de julio de 2026",
                    note = "Para el arreglo del carro",
                    direction = LoanDirection.Lent,
                ),
                payments = listOf(
                    LoanPaymentRowUi(
                        paymentId = "1",
                        amount = "S/ 50.00",
                        methodLabel = "Efectivo",
                        readablePaidAt = "10 de julio de 2026",
                        note = "",
                    ),
                ),
            ),
            onIntent = {},
            onBack = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.CtaInteraction
import com.emm.justchill.core.ui.atoms.FieldError
import com.emm.justchill.core.ui.atoms.PropertySwitchRow
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.atoms.SegmentOption
import com.emm.justchill.core.ui.atoms.SheetDragHandle
import com.emm.justchill.core.ui.atoms.StickyCTA
import com.emm.justchill.core.ui.sheets.AmountInputSheet
import com.emm.justchill.core.ui.sheets.DatePickerSheet
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import kotlinx.datetime.LocalDate

private val PREVIEW_HEIGHT_FOR_WEIGHTED_BODY: Dp = 560.dp

@Composable
fun LoanPaymentSheet(form: LoanPaymentFormUi, onIntent: (LoanDetailIntent) -> Unit) {
    val colors = LocalEmmColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissible = !form.isSaving

    ModalBottomSheet(
        onDismissRequest = { onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentDismiss) },
        sheetState = sheetState,
        sheetGesturesEnabled = dismissible,
        containerColor = colors.bg,
        contentWindowInsets = { WindowInsets.navigationBars },
        dragHandle = { SheetDragHandle() },
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = dismissible,
            shouldDismissOnClickOutside = dismissible,
        ),
    ) {
        LoanPaymentSheetContent(
            form = form,
            onAmountClick = {
                onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentSheetRequested(PaymentSheet.Amount))
            },
            onDateClick = {
                onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentSheetRequested(PaymentSheet.Date))
            },
            onIntent = onIntent,
        )
    }

    if (form.openSheet == PaymentSheet.Amount) {
        AmountInputSheet(
            amountDigits = form.amountDigits,
            title = "Monto del abono",
            tone = AmountTone.Neutral,
            onAmountConfirm = { onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange(it)) },
            onDismiss = { onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentSheetDismissed) },
            subtitle = form.maxAmountLabel?.let { "Máximo $it" },
        )
    }

    if (form.openSheet == PaymentSheet.Date) {
        DatePickerSheet(
            currentDate = form.pickerDate,
            today = form.today,
            shortcuts = form.dateShortcuts,
            onConfirm = { date -> onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentDateSelected(date)) },
            onDismiss = { onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentSheetDismissed) },
        )
    }
}

@Composable
private fun LoanPaymentSheetContent(
    form: LoanPaymentFormUi,
    onAmountClick: () -> Unit,
    onDateClick: () -> Unit,
    onIntent: (LoanDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val sheetLabel: String = if (form.editingPaymentId != null) "Editar abono" else "Registrar abono"

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(bottom = spacing.s2),
        ) {
            SectionHeader(title = sheetLabel)
            LoanAmountRow(amountDigits = form.amountDigits, error = form.amountError, onClick = onAmountClick)
            LoanNoteRow(
                note = form.note,
                onNoteChange = { onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentNoteChange(it)) },
            )
            PropertySwitchRow(
                icon = Icons.Outlined.AccountBalanceWallet,
                label = "Método",
                options = listOf(
                    SegmentOption(PaymentMethod.Cash, PaymentMethod.Cash.label),
                    SegmentOption(PaymentMethod.Transfer, PaymentMethod.Transfer.label),
                ),
                selected = form.method,
                onSelect = { onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentMethodChange(it)) },
            )
            LoanDateRow(label = form.dateLabel, onClick = onDateClick)
        }

        PaymentFailure(message = form.failureMessage, count = form.failureCount)

        StickyCTA(
            label = sheetLabel,
            interaction = when {
                form.isSaving -> CtaInteraction.Loading
                form.isSaveEnabled -> CtaInteraction.Enabled
                else -> CtaInteraction.Disabled
            },
            onClick = { onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm) },
        )
    }
}

@Composable
private fun PaymentFailure(message: String?, count: Int) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        key(count) {
            FieldError(
                message = message,
                modifier = Modifier.padding(horizontal = spacing.s4).padding(top = spacing.s2, bottom = spacing.s3),
            )
        }
    }
}

@Preview
@Composable
private fun LoanPaymentSheetContentPreview() {
    LoanPaymentSheetContentPreviewFrame(
        form = LoanPaymentFormUi(
            loanId = "loan-1",
            today = LocalDate(2026, 8, 21),
            remainingCents = 16_000L,
            amountDigits = "5000",
            note = "Abono en efectivo",
        ),
    )
}

@Preview
@Composable
private fun LoanPaymentSheetContentOverRemainingPreview() {
    LoanPaymentSheetContentPreviewFrame(
        form = LoanPaymentFormUi(
            loanId = "loan-1",
            today = LocalDate(2026, 8, 21),
            remainingCents = 16_000L,
            amountDigits = "50000",
        ),
    )
}

@Preview
@Composable
private fun LoanPaymentSheetContentFailedPreview() {
    LoanPaymentSheetContentPreviewFrame(
        form = LoanPaymentFormUi(
            loanId = "loan-1",
            today = LocalDate(2026, 8, 21),
            remainingCents = 16_000L,
            amountDigits = "5000",
            failureMessage = "Hubo un problema guardando tu data",
            failureCount = 1,
        ),
    )
}

@Composable
private fun LoanPaymentSheetContentPreviewFrame(form: LoanPaymentFormUi) {
    EmmTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PREVIEW_HEIGHT_FOR_WEIGHTED_BODY)
                .background(LocalEmmColors.current.bg),
        ) {
            LoanPaymentSheetContent(
                form = form,
                onAmountClick = {},
                onDateClick = {},
                onIntent = {},
            )
        }
    }
}

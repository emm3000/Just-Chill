package com.emm.justchill.feature.loan.editpayment

import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.editor.LeaveUnsavedSheet
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.DaySheet
import com.emm.justchill.core.ui.sheets.NoteSheet
import com.emm.justchill.core.ui.sheets.TypedAmountSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.PaymentMethodSheet
import kotlinx.datetime.LocalDate

@Composable
internal fun OpenPaymentSheet(page: EditPaymentPage.Editing, today: LocalDate, onIntent: (EditPaymentIntent) -> Unit) {
    val onDismiss: () -> Unit = { onIntent(EditPaymentIntent.SheetDismissed) }

    when (page.sheet) {
        null -> Unit

        EditPaymentSheet.Amount -> TypedAmountSheet(
            title = "¿Cuánto fue?",
            amount = page.amount,
            onDone = { amount -> onIntent(EditPaymentIntent.AmountTyped(amount)) },
        )

        EditPaymentSheet.Method -> PaymentMethodSheet(
            selected = page.method,
            onSelect = { method -> onIntent(EditPaymentIntent.MethodPicked(method)) },
            onDismiss = onDismiss,
        )

        EditPaymentSheet.Day -> DaySheet(
            day = page.date,
            today = today,
            onPick = { date -> onIntent(EditPaymentIntent.DayPicked(date)) },
            onDismiss = onDismiss,
        )

        EditPaymentSheet.Note -> NoteSheet(
            recordId = page.stored.id.value,
            note = page.noteBeingTyped,
            isSaving = page.writing.isRunning,
            onNoteChange = { note -> onIntent(EditPaymentIntent.NoteChanged(note)) },
            onClose = { note -> onIntent(EditPaymentIntent.NoteClosed(note)) },
            rewriteCount = page.noteRewriteCount,
        )

        EditPaymentSheet.LeaveUnsaved -> LeaveUnsavedSheet(
            whatIsLost = "Se pierde lo que cambiaste en este pago.",
            onLeave = { onIntent(EditPaymentIntent.LeaveConfirmed) },
            onStay = onDismiss,
        )
    }
}

@PreviewAtom
@Composable
private fun OpenPaymentSheetPreview() {
    EmmTheme {
        OpenPaymentSheet(
            page = populatedEditPaymentPage().copy(sheet = EditPaymentSheet.LeaveUnsaved),
            today = previewToday,
            onIntent = {},
        )
    }
}

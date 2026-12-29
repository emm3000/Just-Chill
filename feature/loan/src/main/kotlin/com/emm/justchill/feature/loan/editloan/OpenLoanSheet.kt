package com.emm.justchill.feature.loan.editloan

import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.editor.LeaveUnsavedSheet
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.DaySheet
import com.emm.justchill.core.ui.sheets.NoteSheet
import com.emm.justchill.core.ui.sheets.TypedAmountSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.InterestSheet
import com.emm.justchill.feature.loan.personchooser.PersonNameSheet
import com.emm.justchill.feature.loan.personchooser.READER_REFUSED
import com.emm.justchill.feature.loan.personchooser.namedLike
import kotlinx.datetime.LocalDate

@Composable
internal fun OpenLoanSheet(page: EditLoanPage.Editing, today: LocalDate, onIntent: (EditLoanIntent) -> Unit) {
    val onDismiss: () -> Unit = { onIntent(EditLoanIntent.SheetDismissed) }

    when (page.sheet) {
        null -> Unit

        EditLoanSheet.Amount -> TypedAmountSheet(
            title = "¿Cuánto fue?",
            amount = page.amount,
            onDone = { amount -> onIntent(EditLoanIntent.AmountTyped(amount)) },
        )

        EditLoanSheet.Person -> LoanPersonSheet(
            page = page,
            onPick = { name -> onIntent(EditLoanIntent.PersonPicked(name)) },
            onOther = { onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.OtherPerson)) },
            onDismiss = onDismiss,
        )

        EditLoanSheet.OtherPerson -> PersonNameSheet(
            recordId = page.stored.id.value,
            direction = page.stored.direction,
            name = page.otherPersonName,
            namesakes = page.people.namedLike(page.otherPersonName),
            isSaving = page.writing.isRunning,
            onNameChange = { name -> onIntent(EditLoanIntent.OtherPersonNameChanged(name)) },
            onPick = { name -> onIntent(EditLoanIntent.PersonPicked(name)) },
            onConfirm = { name -> onIntent(EditLoanIntent.OtherPersonConfirmed(name)) },
            onDismiss = onDismiss,
            confirmLabel = "Listo",
            confirmState = if (page.otherPersonName.isBlank()) ButtonState.Disabled else ButtonState.Enabled,
            pickLabel = { "Elegir" },
            refusal = if (page.readerRefusals == 0) null else READER_REFUSED,
            refusalCount = page.readerRefusals,
        )

        EditLoanSheet.Day -> DaySheet(
            day = page.date,
            today = today,
            onPick = { date -> onIntent(EditLoanIntent.DayPicked(date)) },
            onDismiss = onDismiss,
        )

        EditLoanSheet.Note -> NoteSheet(
            recordId = page.stored.id.value,
            note = page.noteBeingTyped,
            isSaving = page.writing.isRunning,
            onNoteChange = { note -> onIntent(EditLoanIntent.NoteChanged(note)) },
            onClose = { note -> onIntent(EditLoanIntent.NoteClosed(note)) },
            rewriteCount = page.noteRewriteCount,
        )

        EditLoanSheet.Interest -> InterestSheet(
            recordId = page.stored.id.value,
            interest = page.interest,
            isSaving = page.writing.isRunning,
            onInterestChange = { percentText -> onIntent(EditLoanIntent.InterestChanged(percentText)) },
            onRefuse = { percentText -> onIntent(EditLoanIntent.InterestRefused(percentText)) },
            onClose = { percentText -> onIntent(EditLoanIntent.InterestClosed(percentText)) },
            rewriteCount = page.interestRewriteCount,
        )

        EditLoanSheet.LeaveUnsaved -> LeaveUnsavedSheet(
            whatIsLost = "Se pierde lo que cambiaste en esta deuda.",
            onLeave = { onIntent(EditLoanIntent.LeaveConfirmed) },
            onStay = onDismiss,
        )
    }
}

@PreviewAtom
@Composable
private fun OpenLoanSheetPreview() {
    EmmTheme {
        OpenLoanSheet(
            page = populatedEditLoanPage().copy(sheet = EditLoanSheet.LeaveUnsaved),
            today = previewToday,
            onIntent = {},
        )
    }
}

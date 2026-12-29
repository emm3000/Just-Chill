package com.emm.justchill.feature.transaction.edit.components

import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.editor.LeaveUnsavedSheet
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.DaySheet
import com.emm.justchill.core.ui.sheets.NoteSheet
import com.emm.justchill.core.ui.sheets.TypedAmountSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.edit.EditTransactionIntent
import com.emm.justchill.feature.transaction.edit.EditTransactionPage
import com.emm.justchill.feature.transaction.edit.EditTransactionSheet
import com.emm.justchill.feature.transaction.edit.populatedEditorPage
import com.emm.justchill.feature.transaction.edit.previewToday
import com.emm.justchill.feature.transaction.edit.whatLeavingLoses
import kotlinx.datetime.LocalDate

@Composable
internal fun EditorSheet(
    page: EditTransactionPage.Editing,
    today: LocalDate,
    onIntent: (EditTransactionIntent) -> Unit,
    onAddNewCategory: (NewCategoryRequest) -> Boolean,
    onAddNewAccount: () -> Boolean,
) {
    val onDismiss: () -> Unit = { onIntent(EditTransactionIntent.SheetDismissed) }

    when (page.sheet) {
        null -> Unit

        EditTransactionSheet.Amount -> TypedAmountSheet(
            title = "¿Cuánto fue?",
            amount = page.amount,
            onDone = { amount -> onIntent(EditTransactionIntent.AmountTyped(amount)) },
        )

        EditTransactionSheet.Category -> EditCategorySheet(
            page = page,
            onPick = { category -> onIntent(EditTransactionIntent.CategoryPicked(category)) },
            onRemove = { onIntent(EditTransactionIntent.CategoryRemoved) },
            onAddNewCategory = onAddNewCategory,
            onDismiss = onDismiss,
        )

        EditTransactionSheet.Account -> EditAccountSheet(
            page = page,
            onPick = { account -> onIntent(EditTransactionIntent.AccountPicked(account.accountId)) },
            onAddNewAccount = onAddNewAccount,
            onDismiss = onDismiss,
        )

        EditTransactionSheet.Day -> DaySheet(
            day = page.date,
            today = today,
            onPick = { date -> onIntent(EditTransactionIntent.DayPicked(date)) },
            onDismiss = onDismiss,
        )

        EditTransactionSheet.Note -> NoteSheet(
            recordId = page.stored.transactionId.value,
            note = page.noteBeingTyped,
            isSaving = page.writing.isRunning,
            onNoteChange = { note -> onIntent(EditTransactionIntent.NoteChanged(note)) },
            onClose = { note -> onIntent(EditTransactionIntent.NoteClosed(note)) },
            rewriteCount = page.noteRewriteCount,
        )

        EditTransactionSheet.LeaveUnsaved -> LeaveUnsavedSheet(
            whatIsLost = page.type.whatLeavingLoses,
            onLeave = { onIntent(EditTransactionIntent.LeaveConfirmed) },
            onStay = onDismiss,
        )
    }
}

@PreviewAtom
@Composable
private fun EditorSheetPreview() {
    EmmTheme {
        EditorSheet(
            page = populatedEditorPage().copy(sheet = EditTransactionSheet.LeaveUnsaved),
            today = previewToday,
            onIntent = {},
            onAddNewCategory = { true },
            onAddNewAccount = { true },
        )
    }
}

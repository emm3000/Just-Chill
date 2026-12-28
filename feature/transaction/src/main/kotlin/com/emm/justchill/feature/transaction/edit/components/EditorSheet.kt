package com.emm.justchill.feature.transaction.edit.components

import androidx.compose.runtime.Composable
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.atoms.AskSheet
import com.emm.justchill.core.ui.atoms.AskSheetTone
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
            note = page.note,
            onNoteChange = { note -> onIntent(EditTransactionIntent.NoteChanged(note)) },
            onDismiss = onDismiss,
        )

        EditTransactionSheet.LeaveUnsaved -> LeaveUnsavedSheet(
            type = page.type,
            onLeave = { onIntent(EditTransactionIntent.LeaveConfirmed) },
            onStay = onDismiss,
        )
    }
}

@Composable
private fun LeaveUnsavedSheet(type: TransactionType, onLeave: () -> Unit, onStay: () -> Unit) {
    AskSheet(
        title = "¿Salir sin guardar?",
        text = type.whatLeavingLoses,
        confirmLabel = "Salir sin guardar",
        onConfirm = onLeave,
        dismissLabel = "Seguir editando",
        onDismiss = onStay,
        tone = AskSheetTone.Danger,
    )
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

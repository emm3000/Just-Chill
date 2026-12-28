package com.emm.justchill.feature.transaction.capture

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.atoms.BackBtn
import com.emm.justchill.core.ui.atoms.CtaInteraction
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.atoms.IconBtn
import com.emm.justchill.core.ui.atoms.IconBtnTone
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.atoms.showEmmSnackbar
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.sheets.AccountPickerSheet
import com.emm.justchill.core.ui.sheets.CategoryPickerSheet
import com.emm.justchill.core.ui.sheets.DatePickerSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.transaction.capture.components.CaptureActions
import com.emm.justchill.feature.transaction.capture.components.CapturePage
import com.emm.justchill.feature.transaction.capture.components.CaptureValues
import com.emm.justchill.feature.transaction.capture.components.SaveButtonState
import com.emm.justchill.feature.transaction.split.SplitOfferRow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun EditTransaction(
    transactionId: String,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    onAddNewCategory: (CategoryType) -> Unit,
    onSplit: () -> Unit,
    onAddNewAccount: () -> Unit = {},
    vm: EditTransactionViewModel = koinViewModel(parameters = { parametersOf(transactionId) }),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            EditTransactionEffect.TransactionUpdated -> currentOnBack()

            EditTransactionEffect.TransactionDeleted -> currentOnBack()

            is EditTransactionEffect.ShowError -> snackbarHostState.showEmmSnackbar(
                message = effect.message,
                tone = EmmSnackbarTone.Error,
            )
        }
    }

    EditTransactionContent(
        state = state,
        onIntent = vm::onIntent,
        onBack = onBack,
        onAddNewCategory = onAddNewCategory,
        onAddNewAccount = onAddNewAccount,
        onSplit = onSplit,
    )
}

@Composable
internal fun EditTransactionContent(
    state: EditTransactionUiState,
    onIntent: (EditTransactionIntent) -> Unit,
    onBack: () -> Unit,
    onAddNewCategory: (CategoryType) -> Unit = {},
    onAddNewAccount: () -> Unit = {},
    onSplit: () -> Unit = {},
) {
    CapturePage(
        values = CaptureValues(
            amount = state.amount,
            note = state.description,
            isNoteFocused = state.isNoteFocused,
            transactionType = state.transactionType,
            category = state.categorySelected,
            accountName = state.accountSelected?.name,
            hasNoAccounts = false,
            dateLabel = state.dateLabel,
        ),
        actions = CaptureActions(
            onAmountChange = { onIntent(EditTransactionIntent.OnAmountChange(it)) },
            onNoteChange = { onIntent(EditTransactionIntent.OnDescriptionChange(it)) },
            onNoteFocusChange = { onIntent(EditTransactionIntent.OnNoteFocusChange(it)) },
            onTypeChange = { onIntent(EditTransactionIntent.OnTransactionTypeChange(it)) },
            onSheetRequested = { onIntent(EditTransactionIntent.OnSheetRequested(it)) },
            onAddNewAccount = onAddNewAccount,
            onSave = { onIntent(EditTransactionIntent.OnSave) },
        ),
        saveButton = SaveButtonState(
            label = "Guardar cambios",
            interaction = if (state.isEnabled) CtaInteraction.Enabled else CtaInteraction.Disabled,
        ),
        moreProperties = { SplitOfferRow(offer = state.splitOffer, onSplit = onSplit) },
    ) {
        EditHeader(
            isSpend = state.transactionType == TransactionType.Spend,
            onBack = onBack,
            onDelete = { onIntent(EditTransactionIntent.OnDeleteClick) },
        )
    }

    if (state.openSheet == TransactionSheet.Account) {
        AccountPickerSheet(
            accounts = state.accounts,
            selectedAccountId = state.accountSelected?.accountId?.value,
            onSelect = { onIntent(EditTransactionIntent.OnAccountSelected(it)) },
            onDismiss = { onIntent(EditTransactionIntent.OnSheetDismissed) },
            onAddNew = { onAddNewAccount() },
        )
    }

    if (state.openSheet == TransactionSheet.Category) {
        CategoryPickerSheet(
            frequent = state.frequentCategories,
            other = state.otherCategories,
            search = state::categoriesMatching,
            selectedCategoryId = state.categorySelected?.categoryId?.value,
            onSelect = { onIntent(EditTransactionIntent.OnCategorySelected(it)) },
            onAddNew = { onAddNewCategory(state.transactionType.categoryType) },
            onDismiss = { onIntent(EditTransactionIntent.OnSheetDismissed) },
        )
    }

    if (state.openSheet == TransactionSheet.Date) {
        DatePickerSheet(
            currentDate = state.date,
            today = state.today,
            shortcuts = state.dateShortcuts,
            onConfirm = { date -> onIntent(EditTransactionIntent.OnDateSelected(date)) },
            onDismiss = { onIntent(EditTransactionIntent.OnSheetDismissed) },
        )
    }

    if (state.showDeleteDialog) {
        DeleteTransactionDialog(
            type = state.transactionType,
            amountCents = state.amount,
            accountName = state.accountSelected?.name,
            categoryName = state.categorySelected?.name,
            categoryHue = state.categorySelected?.let { LocalEmmColors.current.resolvedHue(it.colorId) },
            onConfirm = { onIntent(EditTransactionIntent.OnDeleteConfirm) },
            onDismiss = { onIntent(EditTransactionIntent.OnDeleteDismiss) },
        )
    }
}

@Composable
private fun EditHeader(isSpend: Boolean, onBack: () -> Unit, onDelete: () -> Unit) {
    JcTopBar(
        title = if (isSpend) "Editar gasto" else "Editar ingreso",
        left = { BackBtn(onClick = onBack) },
        right = {
            IconBtn(
                icon = Icons.Outlined.Delete,
                onClick = onDelete,
                contentDescription = if (isSpend) "Eliminar gasto" else "Eliminar ingreso",
                tone = IconBtnTone.Danger,
            )
        },
    )
}

@Preview
@Composable
private fun EditTransactionPreview() {
    EmmTheme {
        EditTransactionContent(
            state = EditTransactionUiState(
                date = LocalDate(2026, Month.AUGUST, 10),
                today = LocalDate(2026, Month.AUGUST, 10),
                amount = "8540",
                transactionType = TransactionType.Spend,
                description = "Mercado Vea — pollo y verduras",
            ),
            onIntent = {},
            onBack = {},
        )
    }
}

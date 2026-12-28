package com.emm.justchill.feature.transaction.capture

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.atoms.ControlHeader
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.TwoWayControl
import com.emm.justchill.core.ui.preview.PreviewRedmi15C
import com.emm.justchill.core.ui.preview.PreviewWindowEdges
import com.emm.justchill.core.ui.sheets.AccountPickerSheet
import com.emm.justchill.core.ui.sheets.CategoryPickerSheet
import com.emm.justchill.core.ui.sheets.DatePickerSheet
import com.emm.justchill.core.ui.sheets.NoteSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.transaction.capture.components.PadBody

@Composable
fun AddTransactionScreen(
    vm: AddTransactionViewModel,
    onClose: () -> Unit,
    onSaved: (SavedMovement) -> Unit,
    onAddNewCategory: (CategoryType) -> Unit = {},
    onAddNewAccount: () -> Unit = {},
) {
    val state: AddTransactionUiState by vm.state.collectAsStateWithLifecycle()
    val currentOnSaved: (SavedMovement) -> Unit by rememberUpdatedState(onSaved)

    LaunchedEffect(vm) {
        vm.effect.collect { effect: AddTransactionEffect ->
            when (effect) {
                is AddTransactionEffect.TransactionSaved -> currentOnSaved(effect.movement)
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.onIntent(AddTransactionIntent.OnResumed) }

    AddTransactionScreenContent(
        state = state,
        onIntent = vm::onIntent,
        onClose = onClose,
        onAddNewCategory = onAddNewCategory,
        onAddNewAccount = onAddNewAccount,
    )
}

@Composable
fun AddTransactionScreenContent(
    state: AddTransactionUiState,
    onIntent: (AddTransactionIntent) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onAddNewCategory: (CategoryType) -> Unit = {},
    onAddNewAccount: () -> Unit = {},
) {
    val catalog: PadCatalog = state.catalog

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ControlHeader(exit = HeaderExit.Close(onClose)) {
            TwoWayControl(
                first = TransactionType.Spend,
                second = TransactionType.Income,
                selected = state.transactionType,
                onSelect = { type -> onIntent(AddTransactionIntent.OnTransactionTypeChange(type)) },
                label = TransactionType::padLabel,
            )
        }
        when (catalog) {
            is PadCatalog.Unread -> FailedState(
                title = "No pudimos leer tus cuentas y categorías",
                isRetrying = catalog.isRetrying,
                onRetry = { onIntent(AddTransactionIntent.OnRetryClicked) },
            )

            PadCatalog.Loading, is PadCatalog.Loaded -> PadBody(
                state = state,
                onIntent = onIntent,
                onAddNewAccount = onAddNewAccount,
                modifier = Modifier.weight(1f),
            )
        }
    }

    OpenSheet(
        state = state,
        onIntent = onIntent,
        onAddNewCategory = onAddNewCategory,
        onAddNewAccount = onAddNewAccount,
    )
}

private fun TransactionType.padLabel(): String = when (this) {
    TransactionType.Spend -> "Gasto"
    TransactionType.Income -> "Ingreso"
}

@Composable
private fun OpenSheet(
    state: AddTransactionUiState,
    onIntent: (AddTransactionIntent) -> Unit,
    onAddNewCategory: (CategoryType) -> Unit,
    onAddNewAccount: () -> Unit,
) {
    val onDismiss: () -> Unit = { onIntent(AddTransactionIntent.OnSheetDismissed) }

    when (state.openSheet) {
        AddTransactionSheet.Account -> AccountPickerSheet(
            accounts = state.accounts,
            selectedAccountId = state.accountSelected?.accountId?.value,
            onSelect = { account -> onIntent(AddTransactionIntent.OnAccountSelected(account)) },
            onDismiss = onDismiss,
            onAddNew = onAddNewAccount,
        )

        AddTransactionSheet.Category -> CategoryPickerSheet(
            frequent = emptyList(),
            other = state.categories,
            search = state::categoriesMatching,
            selectedCategoryId = null,
            onSelect = { category -> onIntent(AddTransactionIntent.OnCategoryPicked(category)) },
            onAddNew = { onAddNewCategory(state.transactionType.categoryType) },
            onDismiss = onDismiss,
        )

        AddTransactionSheet.Day -> DatePickerSheet(
            currentDate = state.pickerDate,
            today = state.today,
            shortcuts = state.dateShortcuts,
            onConfirm = { date -> onIntent(AddTransactionIntent.OnDateSelected(date)) },
            onDismiss = onDismiss,
        )

        AddTransactionSheet.Note -> NoteSheet(
            note = state.note,
            onNoteChange = { note -> onIntent(AddTransactionIntent.OnNoteChange(note)) },
            onDismiss = onDismiss,
        )

        null -> Unit
    }
}

@PreviewRedmi15C
@PreviewWindowEdges
@Composable
private fun AddTransactionPopulatedPreview() {
    EmmTheme {
        AddTransactionScreenContent(state = populatedCaptureState(), onIntent = {}, onClose = {})
    }
}

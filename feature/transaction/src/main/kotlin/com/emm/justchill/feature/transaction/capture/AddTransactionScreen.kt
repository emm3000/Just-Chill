package com.emm.justchill.feature.transaction.capture

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.atoms.ControlHeader
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.TwoWayControl
import com.emm.justchill.core.ui.preview.PreviewRedmi15C
import com.emm.justchill.core.ui.preview.PreviewWindowEdges
import com.emm.justchill.core.ui.sheets.DaySheet
import com.emm.justchill.core.ui.sheets.NoteSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.capture.components.AccountSheet
import com.emm.justchill.feature.transaction.capture.components.CategorySheet
import com.emm.justchill.feature.transaction.capture.components.PadBody

private const val NEW_MOVEMENT: String = "newMovement"

@Composable
fun AddTransactionScreen(
    vm: AddTransactionViewModel,
    onClose: () -> Unit,
    onSave: (AddTransactionEffect.TransactionSaved) -> Unit,
    onAddNewCategory: (NewCategoryRequest) -> Boolean = { false },
    onAddNewAccount: () -> Boolean = { false },
) {
    val state: AddTransactionUiState by vm.state.collectAsStateWithLifecycle()
    val currentOnSave: (AddTransactionEffect.TransactionSaved) -> Unit by rememberUpdatedState(onSave)

    LaunchedEffect(vm) {
        vm.effect.collect { effect: AddTransactionEffect ->
            when (effect) {
                is AddTransactionEffect.TransactionSaved -> currentOnSave(effect)
            }
        }
    }

    LifecycleResumeEffect(vm) {
        vm.onIntent(AddTransactionIntent.OnResumed)
        onPauseOrDispose { vm.onIntent(AddTransactionIntent.OnPaused) }
    }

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
    onAddNewCategory: (NewCategoryRequest) -> Boolean = { false },
    onAddNewAccount: () -> Boolean = { false },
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
                onAddNewAccount = { val _: Boolean = onAddNewAccount() },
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
    onAddNewCategory: (NewCategoryRequest) -> Boolean,
    onAddNewAccount: () -> Boolean,
) {
    val onDismiss: () -> Unit = { onIntent(AddTransactionIntent.OnSheetDismissed) }

    when (state.openSheet) {
        AddTransactionSheet.Account -> AccountSheet(
            state = state,
            onIntent = onIntent,
            onAddNewAccount = onAddNewAccount,
        )

        AddTransactionSheet.Category -> CategorySheet(
            state = state,
            onIntent = onIntent,
            onAddNewCategory = onAddNewCategory,
        )

        AddTransactionSheet.Day -> DaySheet(
            day = state.pickerDate,
            today = state.today,
            onPick = { date -> onIntent(AddTransactionIntent.OnDateSelected(date)) },
            onDismiss = onDismiss,
        )

        AddTransactionSheet.Note -> NoteSheet(
            recordId = NEW_MOVEMENT,
            note = state.noteBeingTyped,
            isSaving = state.isSaving,
            onNoteChange = { note -> onIntent(AddTransactionIntent.OnNoteChange(note)) },
            onClose = { note -> onIntent(AddTransactionIntent.OnNoteClosed(note)) },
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

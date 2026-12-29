package com.emm.justchill.feature.loan.addpayment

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
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.preview.PreviewRedmi15C
import com.emm.justchill.core.ui.sheets.DaySheet
import com.emm.justchill.core.ui.sheets.NoteSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.loan.PaymentMethodSheet
import kotlinx.coroutines.flow.collect

private const val NEW_PAYMENT: String = "newPayment"

@Composable
internal fun AddPaymentScreen(
    vm: AddPaymentViewModel,
    onClose: () -> Unit,
    onSave: (AddPaymentEffect.PaymentSaved) -> Unit,
) {
    val state: AddPaymentUiState by vm.state.collectAsStateWithLifecycle()
    val currentOnSave: (AddPaymentEffect.PaymentSaved) -> Unit by rememberUpdatedState(onSave)

    LaunchedEffect(vm) {
        vm.effect.collect { effect: AddPaymentEffect ->
            when (effect) {
                is AddPaymentEffect.PaymentSaved -> currentOnSave(effect)
            }
        }
    }

    LifecycleResumeEffect(vm) {
        vm.onIntent(AddPaymentIntent.OnResumed)
        onPauseOrDispose { vm.onIntent(AddPaymentIntent.OnPaused) }
    }

    AddPaymentScreenContent(state = state, onIntent = vm::onIntent, onClose = onClose)
}

@Composable
internal fun AddPaymentScreenContent(
    state: AddPaymentUiState,
    onIntent: (AddPaymentIntent) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val owed: OwedLoans = state.owed

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(title = state.title(), exit = HeaderExit.Close(onClose))
        when (owed) {
            is OwedLoans.Unread -> FailedState(
                title = "No pudimos leer cuánto falta pagar",
                isRetrying = owed.isRetrying,
                onRetry = { onIntent(AddPaymentIntent.OnRetryClicked) },
                modifier = Modifier.weight(1f),
            )

            OwedLoans.Loading, is OwedLoans.Loaded -> AddPaymentBody(
                state = state,
                onIntent = onIntent,
                modifier = Modifier.weight(1f),
            )
        }
    }

    OpenSheet(state = state, onIntent = onIntent)
}

@Composable
private fun OpenSheet(state: AddPaymentUiState, onIntent: (AddPaymentIntent) -> Unit) {
    val onDismiss: () -> Unit = { onIntent(AddPaymentIntent.OnSheetDismissed) }

    when (state.openSheet) {
        AddPaymentSheet.Method -> PaymentMethodSheet(
            selected = state.method,
            onSelect = { method -> onIntent(AddPaymentIntent.OnMethodSelected(method)) },
            onDismiss = onDismiss,
        )

        AddPaymentSheet.Day -> DaySheet(
            day = state.pickerDate,
            today = state.today,
            onPick = { date -> onIntent(AddPaymentIntent.OnDateSelected(date)) },
            onDismiss = onDismiss,
        )

        AddPaymentSheet.Note -> NoteSheet(
            recordId = NEW_PAYMENT,
            note = state.noteBeingTyped,
            isSaving = state.isSaving,
            onNoteChange = { note -> onIntent(AddPaymentIntent.OnNoteChange(note)) },
            onClose = { note -> onIntent(AddPaymentIntent.OnNoteClosed(note)) },
        )

        null -> Unit
    }
}

@PreviewRedmi15C
@Composable
private fun AddPaymentScreenPreview() {
    EmmTheme {
        AddPaymentScreenContent(state = populatedAddPaymentState(), onIntent = {}, onClose = {})
    }
}

package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.feature.loan.InterestSheet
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
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.atoms.ControlHeader
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.TwoWayControl
import com.emm.justchill.core.ui.preview.PreviewRedmi15C
import com.emm.justchill.core.ui.sheets.DaySheet
import com.emm.justchill.core.ui.sheets.NoteSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun AddLoanScreen(vm: AddLoanViewModel, onClose: () -> Unit, onSave: (SavedLoan) -> Unit) {
    val state: AddLoanUiState by vm.state.collectAsStateWithLifecycle()
    val currentOnSave: (SavedLoan) -> Unit by rememberUpdatedState(onSave)

    LaunchedEffect(vm) {
        vm.effect.collect { effect: AddLoanEffect ->
            when (effect) {
                is AddLoanEffect.LoanSaved -> currentOnSave(effect.loan)
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.onIntent(AddLoanIntent.OnResumed) }

    AddLoanScreenContent(state = state, onIntent = vm::onIntent, onClose = onClose)
}

@Composable
internal fun AddLoanScreenContent(
    state: AddLoanUiState,
    onIntent: (AddLoanIntent) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val knownPeople: KnownPeople = state.knownPeople

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ControlHeader(exit = HeaderExit.Close(onClose)) {
            TwoWayControl(
                first = LoanDirection.Lent,
                second = LoanDirection.Borrowed,
                selected = state.direction,
                onSelect = { direction -> onIntent(AddLoanIntent.OnDirectionChange(direction)) },
                label = LoanDirection::padLabel,
            )
        }
        when (knownPeople) {
            is KnownPeople.Unread -> FailedState(
                title = "No pudimos leer con quién tienes deudas",
                isRetrying = knownPeople.isRetrying,
                onRetry = { onIntent(AddLoanIntent.OnRetryClicked) },
            )

            KnownPeople.Loading, is KnownPeople.Loaded -> AddLoanBody(
                state = state,
                onIntent = onIntent,
                modifier = Modifier.weight(1f),
            )
        }
    }

    OpenSheet(state = state, onIntent = onIntent)
}

@Composable
private fun OpenSheet(state: AddLoanUiState, onIntent: (AddLoanIntent) -> Unit) {
    val onDismiss: () -> Unit = { onIntent(AddLoanIntent.OnSheetDismissed) }

    when (state.openSheet) {
        AddLoanSheet.Day -> DaySheet(
            day = state.pickerDate,
            today = state.today,
            onPick = { date -> onIntent(AddLoanIntent.OnDateSelected(date)) },
            onDismiss = onDismiss,
        )

        AddLoanSheet.Note -> NoteSheet(
            note = state.note,
            onNoteChange = { note -> onIntent(AddLoanIntent.OnNoteChange(note)) },
            onDismiss = onDismiss,
        )

        AddLoanSheet.Interest -> InterestSheet(
            interest = state.interest,
            onInterestChange = { text -> onIntent(AddLoanIntent.OnInterestChange(text)) },
            onDismiss = onDismiss,
        )

        AddLoanSheet.OtherPerson -> OtherPersonSheet(state = state, onIntent = onIntent)

        null -> Unit
    }
}

@PreviewRedmi15C
@Composable
private fun AddLoanScreenPreview() {
    EmmTheme {
        AddLoanScreenContent(state = populatedAddLoanState(), onIntent = {}, onClose = {})
    }
}

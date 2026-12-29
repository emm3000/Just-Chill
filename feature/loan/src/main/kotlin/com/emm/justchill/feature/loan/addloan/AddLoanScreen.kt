package com.emm.justchill.feature.loan.addloan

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
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.atoms.ControlHeader
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.TwoWayControl
import com.emm.justchill.core.ui.preview.PreviewRedmi15C
import com.emm.justchill.core.ui.sheets.DaySheet
import com.emm.justchill.core.ui.sheets.NoteSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.loan.InterestSheet

internal const val NEW_LOAN: String = "newLoan"

@Composable
internal fun AddLoanScreen(vm: AddLoanViewModel, onClose: () -> Unit, onSave: (AddLoanEffect.LoanSaved) -> Unit) {
    val state: AddLoanUiState by vm.state.collectAsStateWithLifecycle()
    val currentOnSave: (AddLoanEffect.LoanSaved) -> Unit by rememberUpdatedState(onSave)

    LaunchedEffect(vm) {
        vm.effect.collect { effect: AddLoanEffect ->
            when (effect) {
                is AddLoanEffect.LoanSaved -> currentOnSave(effect)
            }
        }
    }

    LifecycleResumeEffect(vm) {
        vm.onIntent(AddLoanIntent.OnResumed)
        onPauseOrDispose { vm.onIntent(AddLoanIntent.OnPaused) }
    }

    AddLoanScreenContent(state = state, onIntent = vm::onIntent, onClose = onClose)
}

@Composable
internal fun AddLoanScreenContent(
    state: AddLoanUiState,
    onIntent: (AddLoanIntent) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
        AddLoanBody(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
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
            recordId = NEW_LOAN,
            note = state.noteBeingTyped,
            isSaving = state.isSaving,
            onNoteChange = { note -> onIntent(AddLoanIntent.OnNoteChange(note)) },
            onClose = { note -> onIntent(AddLoanIntent.OnNoteClosed(note)) },
        )

        AddLoanSheet.Interest -> InterestSheet(
            recordId = NEW_LOAN,
            interest = state.interest,
            isSaving = state.isSaving,
            onInterestChange = { text -> onIntent(AddLoanIntent.OnInterestChange(text)) },
            onRefuse = { text -> onIntent(AddLoanIntent.OnInterestRefused(text)) },
            onClose = { text -> onIntent(AddLoanIntent.OnInterestClosed(text)) },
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

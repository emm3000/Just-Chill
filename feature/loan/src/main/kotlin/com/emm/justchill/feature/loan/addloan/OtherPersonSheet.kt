package com.emm.justchill.feature.loan.addloan

import androidx.compose.runtime.Composable
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.personchooser.PersonNameSheet
import com.emm.justchill.feature.loan.personchooser.READER_REFUSED
import com.emm.justchill.feature.loan.saveWords

private const val SAVE_FAILED: String = "No se guardó. Prueba otra vez"
private const val ALREADY_NOTED: String = "Ya la habías anotado. Guarda otra vez para anotar otra"

@Composable
internal fun OtherPersonSheet(state: AddLoanUiState, onIntent: (AddLoanIntent) -> Unit) {
    PersonNameSheet(
        recordId = NEW_LOAN,
        direction = state.direction,
        name = state.otherPersonName,
        namesakes = state.peopleNamedLikeTheOther,
        isSaving = state.isSaving,
        onNameChange = { name -> onIntent(AddLoanIntent.OnOtherPersonNameChange(name)) },
        onPick = { name -> onIntent(AddLoanIntent.OnPersonPicked(name)) },
        onConfirm = { name -> onIntent(AddLoanIntent.OnOtherPersonConfirmed(name)) },
        onDismiss = { onIntent(AddLoanIntent.OnSheetDismissed) },
        confirmLabel = "Guardar ${state.typed.money.balanceFormatted()}",
        confirmState = state.otherPersonButton,
        pickLabel = { name -> state.direction.saveWords(state.typed.money, name) },
        refusal = state.attempt.refusal,
        refusalCount = state.attemptCount,
    )
}

private val AddLoanAttempt.refusal: String?
    get() = when (this) {
        AddLoanAttempt.Failed -> SAVE_FAILED
        AddLoanAttempt.NamedTheReader -> READER_REFUSED
        is AddLoanAttempt.AlreadyNoted -> ALREADY_NOTED
        AddLoanAttempt.None, AddLoanAttempt.AmountMissing, AddLoanAttempt.Running, is AddLoanAttempt.Done -> null
    }

private val AddLoanUiState.otherPersonButton: ButtonState
    get() = when {
        isSaving -> ButtonState.Busy
        otherPersonName.isBlank() || isAskedForAnotherTooSoon -> ButtonState.Disabled
        else -> ButtonState.Enabled
    }

@PreviewAtom
@Composable
private fun OtherPersonSheetPreview() {
    EmmTheme {
        OtherPersonSheet(state = populatedAddLoanState(), onIntent = {})
    }
}

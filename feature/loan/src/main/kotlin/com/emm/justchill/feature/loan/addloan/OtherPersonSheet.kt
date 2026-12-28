package com.emm.justchill.feature.loan.addloan

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.EmmTextField
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.PersonTile
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.sheets.rememberFocusOnceTheWindowHasIt
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

private const val SAVE_FAILED: String = "No se guardó. Prueba otra vez"
private const val ALREADY_NOTED: String = "Ya la habías anotado. Guarda otra vez para anotar otra"

@Composable
internal fun OtherPersonSheet(state: AddLoanUiState, onIntent: (AddLoanIntent) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    EmmSheet(onDismissRequest = { onIntent(AddLoanIntent.OnSheetDismissed) }) {
        SheetTitle(text = state.direction.otherPersonQuestion)
        EmmTextField(
            label = "Nombre",
            value = state.otherPersonName,
            onValueChange = { name -> onIntent(AddLoanIntent.OnOtherPersonNameChange(name)) },
            placeholder = "ej. Ana",
            error = state.attempt.refusal,
            failureCount = state.attemptCount,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onIntent(AddLoanIntent.OnOtherPersonConfirmed) }),
            modifier = Modifier
                .padding(horizontal = spacing.s5)
                .focusRequester(rememberFocusOnceTheWindowHasIt()),
        )
        NamesakeRows(
            state = state,
            onPick = { name -> onIntent(AddLoanIntent.OnPersonPicked(name)) },
            modifier = Modifier.weight(1f, fill = false),
        )
        MainButton(
            label = "Guardar ${state.typed.money.balanceFormatted()}",
            onClick = { onIntent(AddLoanIntent.OnOtherPersonConfirmed) },
            state = state.otherPersonButton,
            modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s3, bottom = spacing.s4),
        )
    }
}

private val AddLoanAttempt.refusal: String?
    get() = when (this) {
        AddLoanAttempt.Failed -> SAVE_FAILED
        is AddLoanAttempt.AlreadyNoted -> ALREADY_NOTED
        AddLoanAttempt.None, AddLoanAttempt.AmountMissing, AddLoanAttempt.Running, is AddLoanAttempt.Done -> null
    }

private val AddLoanUiState.otherPersonButton: ButtonState
    get() = when {
        isSaving -> ButtonState.Busy
        otherPersonName.isBlank() || isAskedForAnotherTooSoon -> ButtonState.Disabled
        else -> ButtonState.Enabled
    }

@Composable
private fun NamesakeRows(state: AddLoanUiState, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        state.peopleNamedLikeTheOther.forEach { name: String ->
            ListRow(
                title = name,
                end = RowEnd.Bare,
                lead = { PersonTile(name = name) },
                action = LabeledAction(label = state.direction.saveWords(state.typed.money, name)) { onPick(name) },
            )
        }
    }
}

@PreviewAtom
@Composable
private fun OtherPersonSheetPreview() {
    EmmTheme {
        OtherPersonSheet(state = populatedAddLoanState(), onIntent = {})
    }
}

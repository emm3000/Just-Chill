package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.BackBtn
import com.emm.justchill.core.ui.atoms.CtaInteraction
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.StickyCTA
import com.emm.justchill.core.ui.atoms.UnderlineTextField
import com.emm.justchill.core.ui.atoms.rewrittenTo
import com.emm.justchill.core.ui.atoms.showEmmSnackbar
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.preview.PreviewRedmi15C
import com.emm.justchill.core.ui.sheets.AmountInputSheet
import com.emm.justchill.core.ui.sheets.DatePickerSheet
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AddEditLoanScreen(
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    loanId: String? = null,
    vm: AddEditLoanViewModel = koinViewModel(
        parameters = { parametersOf(loanId) },
    ),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            AddEditLoanEffect.NavigateBack -> currentOnBack()

            is AddEditLoanEffect.ShowError -> snackbarHostState.showEmmSnackbar(
                message = effect.message,
                tone = EmmSnackbarTone.Error,
            )
        }
    }

    AddEditLoanContent(
        state = state,
        onIntent = vm::onIntent,
        onBack = onBack,
    )
}

@Composable
private fun AddEditLoanContent(
    state: AddEditLoanUiState,
    onIntent: (AddEditLoanIntent) -> Unit,
    onBack: () -> Unit = {},
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        val title: String = if (state.isEdit) "Editar préstamo" else "Nuevo préstamo"
        JcTopBar(
            title = title,
            left = { BackBtn(onClick = onBack) },
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = spacing.s2),
        ) {
            LoanAmountRow(
                amountDigits = state.amountDigits,
                error = state.amountError,
                onClick = { onIntent(AddEditLoanIntent.OnSheetRequested(LoanFormSheet.Amount)) },
            )
            LoanNoteRow(note = state.note, onNoteChange = { onIntent(AddEditLoanIntent.OnNoteChange(it)) })
            LoanPersonRows(
                personName = state.personName,
                offeredPeople = state.offeredPeople,
                onPersonNameChange = { onIntent(AddEditLoanIntent.OnPersonNameChange(it)) },
            )
            PropertyRow(icon = Icons.Outlined.Percent, label = "Interés %") {
                InterestPercentField(
                    text = state.interestPercentText,
                    error = state.interestError,
                    onTextChange = { onIntent(AddEditLoanIntent.OnInterestPercentChange(it)) },
                )
            }
            LoanDateRow(
                label = state.dateLabel,
                onClick = { onIntent(AddEditLoanIntent.OnSheetRequested(LoanFormSheet.Date)) },
            )
        }

        val ctaLabel: String = if (state.isEdit) "Guardar cambios" else "Crear préstamo"
        StickyCTA(
            label = ctaLabel,
            interaction = when {
                state.isSaving -> CtaInteraction.Loading
                state.isSaveEnabled -> CtaInteraction.Enabled
                else -> CtaInteraction.Disabled
            },
            onClick = { onIntent(AddEditLoanIntent.Save) },
        )
    }

    if (state.openSheet == LoanFormSheet.Amount) {
        AmountInputSheet(
            amountDigits = state.amountDigits,
            title = "Monto del préstamo",
            tone = AmountTone.Neutral,
            onAmountConfirm = { onIntent(AddEditLoanIntent.OnAmountChange(it)) },
            onDismiss = { onIntent(AddEditLoanIntent.OnSheetDismissed) },
        )
    }

    if (state.openSheet == LoanFormSheet.Date) {
        DatePickerSheet(
            currentDate = state.pickerDate,
            today = state.today,
            shortcuts = state.dateShortcuts,
            onConfirm = { date -> onIntent(AddEditLoanIntent.OnDateSelected(date)) },
            onDismiss = { onIntent(AddEditLoanIntent.OnSheetDismissed) },
        )
    }
}

@Composable
private fun InterestPercentField(text: String, error: String?, onTextChange: (String) -> Unit) {
    var lastEdit by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(text, TextRange(text.length)))
    }
    UnderlineTextField(
        value = lastEdit.rewrittenTo(text),
        onValueChange = { edited ->
            lastEdit = edited
            if (edited.text != text) onTextChange(edited.text)
        },
        placeholder = "0",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        error = error,
    )
}

@Preview
@PreviewRedmi15C
@Composable
private fun AddEditLoanScreenPreview() {
    EmmTheme {
        AddEditLoanContent(
            state = AddEditLoanUiState(
                today = LocalDate(2026, 8, 21),
                personName = "Juan",
                personSuggestions = listOf("Juan", "María"),
                amountDigits = "20000",
                interestPercentText = "12.5",
                isSaveEnabled = true,
            ),
            onIntent = {},
        )
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun AddEditLoanScreenEmptyPreview() {
    EmmTheme {
        AddEditLoanContent(
            state = AddEditLoanUiState(today = LocalDate(2026, 8, 21)),
            onIntent = {},
        )
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun AddEditLoanScreenEditPreview() {
    EmmTheme {
        AddEditLoanContent(
            state = AddEditLoanUiState(
                today = LocalDate(2026, 8, 21),
                isEdit = true,
                personName = "María",
                amountDigits = "35000",
                interestPercentText = "8",
                note = "Prestado por transferencia",
                isSaveEnabled = true,
            ),
            onIntent = {},
        )
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun AddEditLoanScreenSavingPreview() {
    EmmTheme {
        AddEditLoanContent(
            state = AddEditLoanUiState(
                today = LocalDate(2026, 8, 21),
                personName = "Juan",
                amountDigits = "20000",
                interestPercentText = "12.5",
                isSaveEnabled = true,
                isSaving = true,
            ),
            onIntent = {},
        )
    }
}

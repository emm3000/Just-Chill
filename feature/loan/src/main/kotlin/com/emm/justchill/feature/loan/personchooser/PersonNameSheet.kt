package com.emm.justchill.feature.loan.personchooser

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
import com.emm.justchill.core.domain.loan.LoanDirection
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

@Composable
internal fun PersonNameSheet(
    direction: LoanDirection,
    name: String,
    namesakes: List<String>,
    onNameChange: (String) -> Unit,
    onPick: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String,
    confirmState: ButtonState,
    pickLabel: (String) -> String,
    refusal: String? = null,
    refusalCount: Int = 0,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    EmmSheet(onDismissRequest = onDismiss) {
        SheetTitle(text = direction.personQuestion)
        EmmTextField(
            label = "Nombre",
            value = name,
            onValueChange = onNameChange,
            placeholder = "ej. Ana",
            error = refusal,
            failureCount = refusalCount,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onConfirm() }),
            modifier = Modifier
                .padding(horizontal = spacing.s5)
                .focusRequester(rememberFocusOnceTheWindowHasIt()),
        )
        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            namesakes.forEach { namesake: String ->
                ListRow(
                    title = namesake,
                    end = RowEnd.Bare,
                    lead = { PersonTile(name = namesake) },
                    action = LabeledAction(label = pickLabel(namesake)) { onPick(namesake) },
                )
            }
        }
        MainButton(
            label = confirmLabel,
            onClick = onConfirm,
            state = confirmState,
            modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s3, bottom = spacing.s4),
        )
    }
}

@PreviewAtom
@Composable
private fun PersonNameSheetPreview() {
    EmmTheme {
        PersonNameSheet(
            direction = LoanDirection.Lent,
            name = "Ana",
            namesakes = listOf("Ana Torres"),
            onNameChange = {},
            onPick = {},
            onConfirm = {},
            onDismiss = {},
            confirmLabel = "Listo",
            confirmState = ButtonState.Enabled,
            pickLabel = { "Elegir" },
        )
    }
}

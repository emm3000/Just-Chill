package com.emm.justchill.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.LineBreak
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.EmmTextField
import com.emm.justchill.core.ui.atoms.FailureLine
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.atoms.QuietButtonTone
import com.emm.justchill.core.ui.atoms.TypedText
import com.emm.justchill.core.ui.atoms.rememberTypedText
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun AccountEditorSheet(
    editor: AccountEditorUi,
    deletion: AccountDeletion?,
    onIntent: (AccountsIntent) -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val inTheColumn: Modifier = Modifier.padding(horizontal = spacing.s5)
    val writeFailure: String? = editor.problem?.writeLine()
    val name: TypedText = rememberTypedText(
        recordId = editor.stored?.accountId?.value.orEmpty(),
        startingText = editor.name,
        onTextChange = { typed: String -> onIntent(AccountsIntent.NameChanged(typed)) },
        canChange = editor::canChangeName,
        onRefuse = { typed: String -> onIntent(AccountsIntent.NameRefused(typed)) },
    )

    EmmSheet(
        onDismissRequest = { onIntent(AccountsIntent.EditorDismissed) },
        isDismissible = !editor.isBusy,
    ) {
        EditorFields(
            editor = editor,
            name = name,
            onIntent = onIntent,
            modifier = inTheColumn.weight(1f, fill = false),
        )
        FailureLine(
            message = writeFailure,
            failureCount = editor.failureCount,
            modifier = inTheColumn.padding(top = if (writeFailure == null) spacing.s0 else spacing.s4),
        )
        MainButton(
            label = if (editor.stored == null) "Agregar" else "Guardar cambios",
            onClick = { onIntent(AccountsIntent.SaveClicked(name.text)) },
            state = editor.saveButtonState(),
            modifier = inTheColumn.fillMaxWidth().padding(top = spacing.s5, bottom = spacing.s3),
        )
        if (editor.stored != null && deletion != null) {
            DeletionOf(
                accountName = editor.stored.name,
                deletion = deletion,
                isEnabled = !editor.isBusy,
                onDelete = { onIntent(AccountsIntent.DeleteClicked) },
                modifier = inTheColumn.fillMaxWidth().padding(bottom = spacing.s3),
            )
        }
    }
}

@Composable
private fun EditorFields(
    editor: AccountEditorUi,
    name: TypedText,
    onIntent: (AccountsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.s4),
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
    ) {
        Text(
            text = editor.stored?.name ?: "¿Con qué más pagas?",
            style = LocalEmmType.current.headlineM.copy(lineBreak = LineBreak.Heading),
            color = LocalEmmColors.current.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        EmmTextField(
            label = "Nombre",
            typed = name,
            placeholder = "Caja Arequipa",
            error = editor.problem?.nameLine(),
            failureCount = editor.failureCount,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
        )
        AccountTypePicker(
            selected = editor.type,
            onSelect = { type: AccountType -> onIntent(AccountsIntent.TypeSelected(type)) },
        )
    }
}

@Composable
private fun DeletionOf(
    accountName: String,
    deletion: AccountDeletion,
    isEnabled: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val refusal: String? = deletion.refusalLine(accountName)

    if (refusal == null) {
        QuietButton(
            label = "Borrar $accountName",
            onClick = onDelete,
            tone = QuietButtonTone.Danger,
            isEnabled = isEnabled,
            modifier = modifier,
        )
    } else {
        Text(
            text = refusal,
            style = LocalEmmType.current.bodyM,
            color = LocalEmmColors.current.textSecondary,
            modifier = modifier,
        )
    }
}

private fun AccountEditorUi.saveButtonState(): ButtonState = when {
    task == AccountEditorTask.Saving -> ButtonState.Busy
    isBusy || !hasSomethingToSave -> ButtonState.Disabled
    else -> ButtonState.Enabled
}

@PreviewAtom
@Composable
private fun AccountEditorSheetPreview() {
    EmmTheme {
        AccountEditorSheet(
            editor = AccountEditorUi(Account(AccountId("yape"), "Yape", AccountType.Wallet)),
            deletion = AccountDeletion.RefusedByMovements(movementCount = 214),
            onIntent = {},
        )
    }
}

@PreviewAtom
@Composable
private fun NewAccountSheetPreview() {
    EmmTheme {
        AccountEditorSheet(
            editor = AccountEditorUi(problem = AccountEditorProblem.NameMissing, failureCount = 1),
            deletion = null,
            onIntent = {},
        )
    }
}

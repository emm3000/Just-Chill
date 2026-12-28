package com.emm.justchill.feature.account

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.ui.atoms.AnnouncedFieldError
import com.emm.justchill.core.ui.atoms.EmmDialog
import com.emm.justchill.core.ui.atoms.UnderlineTextField
import com.emm.justchill.core.ui.atoms.inFlightDialogProperties
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun EditAccountDialog(
    edit: AccountEditUi,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    EmmDialog(
        title = "Editar cuenta",
        confirmLabel = "Guardar",
        onConfirm = onConfirm,
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
        properties = inFlightDialogProperties(edit.isSaving),
        actionsEnabled = !edit.isSaving,
    ) {
        EditAccountFields(edit = edit, onNameChange = onNameChange)
    }
}

@Composable
internal fun EditAccountFields(edit: AccountEditUi, onNameChange: (String) -> Unit) {
    Column {
        Text(text = "Nombre", style = LocalEmmType.current.bodyM, color = LocalEmmColors.current.textSecondary)
        UnderlineTextField(value = edit.name, onValueChange = onNameChange, placeholder = "ejm. Gasto diario")
        AnnouncedFieldError(message = edit.failureMessage, failureCount = edit.failureCount)
    }
}

private val previewEdit: AccountEditUi =
    AccountEditUi(account = Account(accountId = AccountId("1"), name = "BCP", type = AccountType.Bank))

@Preview
@Composable
private fun EditAccountDialogPreview() {
    EmmTheme {
        EditAccountDialog(edit = previewEdit, onNameChange = {}, onConfirm = {}, onDismiss = {})
    }
}

@Preview
@Composable
private fun EditAccountDialogFailedPreview() {
    EmmTheme {
        EditAccountDialog(
            edit = previewEdit.withFailure("Hubo un problema guardando tu data"),
            onNameChange = {},
            onConfirm = {},
            onDismiss = {},
        )
    }
}

package com.emm.justchill.feature.account

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.ui.atoms.EmmDialog
import com.emm.justchill.core.ui.atoms.UnderlineTextField
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun EditAccountDialog(
    name: String,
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
    ) {
        Text(text = "Nombre", style = LocalEmmType.current.bodyM, color = LocalEmmColors.current.textSecondary)
        UnderlineTextField(value = name, onValueChange = onNameChange, placeholder = "ejm. Gasto diario")
    }
}

@Preview
@Composable
private fun EditAccountDialogPreview() {
    EmmTheme {
        EditAccountDialog(name = "BCP", onNameChange = {}, onConfirm = {}, onDismiss = {})
    }
}

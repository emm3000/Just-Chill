package com.emm.justchill.feature.account

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.ui.atoms.EmmDialog
import com.emm.justchill.core.ui.atoms.IconBtnTone
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun DeleteAccountDialog(accountName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    EmmDialog(
        title = "¿Borrar «$accountName»?",
        confirmLabel = "Borrar",
        onConfirm = onConfirm,
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
        confirmTone = IconBtnTone.Danger,
    ) {
        Text(
            text = "Si tiene movimientos asociados, no se puede borrar.",
            style = LocalEmmType.current.bodyM,
            color = LocalEmmColors.current.textSecondary,
        )
    }
}

@Preview
@Composable
private fun DeleteAccountDialogPreview() {
    EmmTheme {
        DeleteAccountDialog(accountName = "BCP", onConfirm = {}, onDismiss = {})
    }
}

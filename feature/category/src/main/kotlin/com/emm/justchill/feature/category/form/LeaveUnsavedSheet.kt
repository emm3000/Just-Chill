package com.emm.justchill.feature.category.form

import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.AskSheet
import com.emm.justchill.core.ui.atoms.AskSheetTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme

@Composable
internal fun LeaveUnsavedSheet(text: String, onLeave: () -> Unit, onStay: () -> Unit) {
    AskSheet(
        title = "¿Salir sin guardar?",
        text = text,
        confirmLabel = "Salir sin guardar",
        onConfirm = onLeave,
        dismissLabel = "Seguir editando",
        onDismiss = onStay,
        tone = AskSheetTone.Danger,
    )
}

@PreviewAtom
@Composable
private fun LeaveUnsavedSheetPreview() {
    EmmTheme { LeaveUnsavedSheet(text = "Se pierde lo que cambiaste en «Comida».", onLeave = {}, onStay = {}) }
}

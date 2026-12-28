package com.emm.justchill.core.ui.editor

import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.AskSheet
import com.emm.justchill.core.ui.atoms.AskSheetTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme

@Composable
fun LeaveUnsavedSheet(whatIsLost: String, onLeave: () -> Unit, onStay: () -> Unit) {
    AskSheet(
        title = "¿Salir sin guardar?",
        text = whatIsLost,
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
    EmmTheme { LeaveUnsavedSheet(whatIsLost = "Se pierde lo que cambiaste en este gasto.", onLeave = {}, onStay = {}) }
}

package com.emm.justchill.core.ui.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.FailureLine
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun EditorFoot(
    message: String?,
    messageCount: Int,
    saving: ButtonState?,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = spacing.s5).padding(top = spacing.s2)) {
        FailureLine(
            message = message,
            failureCount = messageCount,
            modifier = Modifier.padding(bottom = if (message == null) spacing.s0 else spacing.s2),
        )
        if (saving != null) {
            MainButton(label = "Guardar cambios", onClick = onSave, state = saving)
            QuietButton(
                label = "Dejar como estaba",
                onClick = onDiscard,
                isEnabled = saving != ButtonState.Busy,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@PreviewAtom
@Composable
private fun EditorFootPreview() {
    EmmTheme {
        EditorFoot(
            message = "No se guardó. Prueba otra vez",
            messageCount = 1,
            saving = ButtonState.Enabled,
            onSave = {},
            onDiscard = {},
        )
    }
}

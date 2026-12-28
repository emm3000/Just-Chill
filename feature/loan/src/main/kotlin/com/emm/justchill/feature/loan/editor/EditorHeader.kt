package com.emm.justchill.feature.loan.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.atoms.QuietButtonTone
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun EditorHeader(title: String, onBack: () -> Unit, deleteButton: (@Composable () -> Unit)?) {
    ScreenHeader(
        title = title,
        exit = HeaderExit.Back(onBack),
        actionsArtwork = LocalEmmSpacing.current.s4,
        actions = deleteButton?.let { button: @Composable () -> Unit -> { button() } },
    )
}

@Composable
internal fun DeleteButton(spokenLabel: String, isEnabled: Boolean, onDelete: () -> Unit) {
    QuietButton(
        label = "Borrar",
        onClick = onDelete,
        tone = QuietButtonTone.Danger,
        isEnabled = isEnabled,
        modifier = Modifier.semantics { contentDescription = spokenLabel },
    )
}

@PreviewAtom
@Composable
private fun EditorHeaderPreview() {
    EmmTheme {
        EditorHeader(
            title = "Deuda",
            onBack = {},
            deleteButton = { DeleteButton(spokenLabel = "Borrar deuda", isEnabled = true, onDelete = {}) },
        )
    }
}

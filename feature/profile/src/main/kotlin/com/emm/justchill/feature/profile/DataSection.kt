package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.SectionTitle

@Composable
internal fun DataSection(state: ProfileUiState, onExportClick: () -> Unit, onBringCopyClick: () -> Unit) {
    Column {
        SectionTitle(title = "Tus datos")
        SettingsRow(
            icon = Icons.Rounded.Download,
            title = "Guardar en un archivo",
            secondLine = state.exportLine,
            action = LabeledAction(label = "Elegir qué guardar", onClick = onExportClick),
        )
        SettingsRow(
            icon = Icons.Rounded.Upload,
            title = "Traer una copia",
            secondLine = "Desde un archivo que guardaste",
            action = LabeledAction(label = "Elegir el archivo", onClick = onBringCopyClick)
                .takeUnless { state.isSavingFile },
        )
    }
}

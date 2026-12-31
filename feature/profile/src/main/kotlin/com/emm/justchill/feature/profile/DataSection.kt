package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.SectionTitle

@Composable
internal fun DataSection(
    state: ProfileUiState,
    onExportClick: () -> Unit,
    onDriveCopyClick: () -> Unit,
    onBringCopyClick: () -> Unit,
) {
    val hasCopiesInDrive: Boolean = state.driveCopyLine != null
    Column {
        SectionTitle(title = "Tus datos")
        if (hasCopiesInDrive) {
            SettingsRow(
                icon = Icons.Rounded.CloudUpload,
                title = "Copia en Google Drive",
                secondLine = state.driveCopyLine,
                action = LabeledAction(label = "Ver tu copia en Google Drive", onClick = onDriveCopyClick),
            )
        }
        SettingsRow(
            icon = Icons.Rounded.Download,
            title = "Guardar en un archivo",
            secondLine = state.exportLine,
            action = LabeledAction(label = "Elegir qué guardar", onClick = onExportClick),
        )
        SettingsRow(
            icon = Icons.Rounded.Upload,
            title = "Traer una copia",
            secondLine = if (hasCopiesInDrive) "Desde Google Drive o un archivo" else "Desde un archivo que guardaste",
            action = LabeledAction(
                label = if (hasCopiesInDrive) {
                    "Buscar una copia en Google Drive o en un archivo"
                } else {
                    "Buscar una copia en un archivo"
                },
                onClick = onBringCopyClick,
            ).takeUnless { state.isSavingFile },
        )
    }
}

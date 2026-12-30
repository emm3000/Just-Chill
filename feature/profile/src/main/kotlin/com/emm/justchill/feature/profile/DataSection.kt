package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.feature.profile.cloud.OPEN_CLOUD_COPY
import com.emm.justchill.feature.profile.cloud.toLine

@Composable
internal fun DataSection(
    state: ProfileUiState,
    onCloudCopyClick: () -> Unit,
    onExportClick: () -> Unit,
    onBringCopyClick: () -> Unit,
) {
    Column {
        SectionTitle(title = "Tus datos")
        if (state.isCloudBackupAvailable) {
            SettingsRow(
                icon = Icons.Rounded.Cloud,
                title = "Copia en la nube",
                secondLine = state.cloudCopy.toLine(),
                action = LabeledAction(label = OPEN_CLOUD_COPY, onClick = onCloudCopyClick),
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
            secondLine = state.importLine,
            action = LabeledAction(
                label = if (state.isCloudBackupAvailable) "Elegir de dónde" else "Elegir el archivo",
                onClick = onBringCopyClick,
            ),
            end = if (state.isCloudBackupAvailable) RowEnd.Chevron else RowEnd.Bare,
        )
    }
}

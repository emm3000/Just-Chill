package com.emm.justchill.feature.profile

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.runtime.Composable

@Composable
internal fun DataSection(
    state: ProfileUiState,
    exportActions: ExportActions,
    onImportClick: () -> Unit,
    onImportConfirm: () -> Unit,
    onDialogDismiss: () -> Unit,
) {
    if (state.dialog == ProfileDialog.Import) {
        ImportBackupDialog(
            warning = state.importWarning,
            onConfirm = onImportConfirm,
            onDismiss = onDialogDismiss,
        )
    }

    if (state.dialog == ProfileDialog.Export) {
        ExportSheet(
            op = state.op,
            csvFailure = state.csvFailure,
            actions = exportActions,
            onDismiss = onDialogDismiss,
        )
    }

    ProfileSection(title = "Datos") {
        ProfileRow(
            icon = Icons.Outlined.FileDownload,
            label = "Exportar mi data",
            meta = if (state.op == ProfileOp.Exporting) "Preparando…" else state.lastExportLabel,
            enabled = state.op == ProfileOp.None,
            busy = state.op == ProfileOp.Exporting,
            onClick = exportActions.onOpen,
        )
        ProfileRow(
            icon = Icons.Outlined.FileUpload,
            label = "Importar respaldo",
            meta = if (state.op == ProfileOp.Importing) "Importando…" else "Reemplaza todo lo que hay",
            enabled = state.op == ProfileOp.None,
            busy = state.op == ProfileOp.Importing,
            onClick = onImportClick,
        )
    }
}

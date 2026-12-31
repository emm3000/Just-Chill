package com.emm.justchill.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.shared.backup.CopySource
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.profile.drive.DriveCopiesSection
import com.emm.justchill.feature.profile.replace.ReplaceSheet

@Composable
internal fun BringCopyScreen(
    state: BringCopyUiState,
    isFileOnItsWay: Boolean,
    onBack: () -> Unit,
    onFromDriveClick: () -> Unit,
    onFromFileClick: () -> Unit,
    onUpdateAppClick: () -> Unit,
    onIntent: (BringCopyIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val isBringing: Boolean = isFileOnItsWay || state.isBringing

    OpenSheet(sheet = state.sheet, onUpdateAppClick = onUpdateAppClick, onIntent = onIntent)

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(title = "Traer una copia", exit = HeaderExit.Back(onBack))
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                text = "Tus movimientos vuelven tal como los dejaste.",
                style = LocalEmmType.current.bodyL,
                color = LocalEmmColors.current.textSecondary,
                modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s1, bottom = spacing.s2),
            )
            if (state.isDriveOffered) {
                DriveRow(isSearching = state.isSearchingDrive, isEnabled = !isBringing, onClick = onFromDriveClick)
            }
            FileRow(
                isBringingIt = isBringing && state.driveCopyOnItsWay == null,
                isEnabled = !isBringing,
                onClick = onFromFileClick,
            )
            DriveCopiesSection(
                search = state.driveSearch,
                isSearching = state.isSearchingDrive,
                copyOnItsWay = state.driveCopyOnItsWay,
                canChoose = !isBringing,
                onChoose = { copy: DriveCopy -> onIntent(BringCopyIntent.DriveCopyChosen(copy)) },
                onRetry = onFromDriveClick,
            )
        }
    }
}

@Composable
private fun DriveRow(isSearching: Boolean, isEnabled: Boolean, onClick: () -> Unit) {
    val canSearch: Boolean = isEnabled && !isSearching
    ListRow(
        title = "Desde Google Drive",
        secondLine = if (isSearching) "Buscando tus copias…" else "Las que la app guardó sola",
        end = if (canSearch) RowEnd.Chevron else RowEnd.Bare,
        lead = { IconPlate(icon = Icons.Rounded.CloudDownload) },
        action = LabeledAction(label = "Buscar tus copias", onClick = onClick).takeIf { canSearch },
    )
}

@Composable
private fun FileRow(isBringingIt: Boolean, isEnabled: Boolean, onClick: () -> Unit) {
    ListRow(
        title = "Desde un archivo",
        secondLine = if (isBringingIt) "Trayendo tu copia…" else "El que guardaste antes",
        end = if (isEnabled) RowEnd.Chevron else RowEnd.Bare,
        lead = { IconPlate(icon = Icons.Rounded.Description) },
        action = LabeledAction(label = "Elegir el archivo", onClick = onClick).takeIf { isEnabled },
    )
}

@Composable
private fun OpenSheet(sheet: BringCopySheet, onUpdateAppClick: () -> Unit, onIntent: (BringCopyIntent) -> Unit) {
    val dismiss: () -> Unit = { onIntent(BringCopyIntent.SheetDismissed) }
    when (sheet) {
        BringCopySheet.None -> Unit

        is BringCopySheet.Replace -> ReplaceSheet(
            question = sheet.question,
            onSaveFirst = { onIntent(BringCopyIntent.SavePhoneFirstClicked) },
            onConfirm = { onIntent(BringCopyIntent.ReplaceConfirmed) },
            onDismiss = dismiss,
        )

        is BringCopySheet.FileRefused -> FileRefusedSheet(
            reason = sheet.reason,
            source = sheet.source,
            onChooseAnother = when (sheet.source) {
                CopySource.File -> ({ onIntent(BringCopyIntent.ChooseFileClicked) })
                CopySource.Drive -> dismiss
            },
            onUpdateApp = {
                dismiss()
                onUpdateAppClick()
            },
            onDismiss = dismiss,
        )
    }
}

@Preview
@Composable
private fun BringCopyScreenPreview() {
    EmmTheme {
        BringCopyScreen(
            state = BringCopyUiState(),
            isFileOnItsWay = false,
            onBack = {},
            onFromDriveClick = {},
            onFromFileClick = {},
            onUpdateAppClick = {},
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun BringCopyScreenLightPreview() {
    EmmTheme(isDark = false) {
        BringCopyScreen(
            state = BringCopyUiState(),
            isFileOnItsWay = true,
            onBack = {},
            onFromDriveClick = {},
            onFromFileClick = {},
            onUpdateAppClick = {},
            onIntent = {},
        )
    }
}

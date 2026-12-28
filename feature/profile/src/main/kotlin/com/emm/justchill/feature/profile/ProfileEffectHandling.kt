package com.emm.justchill.feature.profile

import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.NavHostBindings

internal fun NavHostBindings.handle(effect: ProfileEffect, onIntent: (ProfileIntent) -> Unit) {
    when (effect) {
        is ProfileEffect.ShowError -> showMessage(effect.error.toUserMessage(), EmmSnackbarTone.Error)

        is ProfileEffect.ShowReadError ->
            showMessage(effect.error.toUserMessage(), EmmSnackbarTone.Error) { false }

        is ProfileEffect.ExportReady ->
            platform.requestExport(effect.fileName, effect.json) { result: FileSaveResult ->
                onIntent(ProfileIntent.ExportFinished(result))
            }

        ProfileEffect.PickCopy -> if (platform.supportsBackup) {
            platform.requestImport { onIntent(ProfileIntent.PickerClosed) }
        } else {
            onIntent(ProfileIntent.PickerClosed)
        }

        is ProfileEffect.CsvReady -> platform.shareCsv(effect.fileName, effect.content) {
            onIntent(ProfileIntent.CsvShareFailed)
        }

        is ProfileEffect.Notify -> showMessage(
            text = effect.message.toText(),
            tone = effect.message.tone(),
            isStillTrue = effect::isWorthReadingLater,
        )
    }
}

private fun ProfileMessage.tone(): EmmSnackbarTone = when (this) {
    ProfileMessage.ExportFailed,
    ProfileMessage.ExportIncomplete,
    ProfileMessage.CsvExportFailed,
    ProfileMessage.ImportFailed,
    ProfileMessage.OperationInProgress,
    is ProfileMessage.BackupFailed,
    ProfileMessage.BackupNeedsAccount,
    ProfileMessage.BackupNeedsDisclosure,
    ProfileMessage.BackupVerifyFailed,
    is ProfileMessage.BackupNotVerified,
    -> EmmSnackbarTone.Error

    ProfileMessage.SessionClosed,
    ProfileMessage.SessionClosedLocallyOnly,
    ProfileMessage.AccountDeleted,
    ProfileMessage.ExportDone,
    is ProfileMessage.ImportDone,
    ProfileMessage.BackupDone,
    is ProfileMessage.BackupVerified,
    -> EmmSnackbarTone.Success
}

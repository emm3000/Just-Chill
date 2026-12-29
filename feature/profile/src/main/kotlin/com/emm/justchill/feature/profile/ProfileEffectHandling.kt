package com.emm.justchill.feature.profile

import androidx.lifecycle.viewModelScope
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.NavHostBindings
import kotlinx.coroutines.isActive

internal fun NavHostBindings.handle(effect: ProfileEffect, vm: ProfileViewModel, onCopiesOffer: () -> Unit = {}) {
    when (effect) {
        ProfileEffect.OfferCopies -> onCopiesOffer()

        is ProfileEffect.ShowError -> showMessage(effect.error.toUserMessage(), EmmSnackbarTone.Error)

        is ProfileEffect.ShowReadError ->
            showMessage(effect.error.toUserMessage(), EmmSnackbarTone.Error) { false }

        is ProfileEffect.ExportReady ->
            platform.requestExport(effect.fileName, effect.json) { result: FileSaveResult ->
                vm.onIntent(ProfileIntent.ExportFinished(result))
                if (vm.isClosed()) showFailureOf(result)
            }

        ProfileEffect.PickCopy -> if (platform.supportsBackup) {
            platform.requestImport { vm.onIntent(ProfileIntent.PickerClosed) }
        } else {
            vm.onIntent(ProfileIntent.PickerClosed)
        }

        is ProfileEffect.CsvReady -> platform.shareCsv(effect.fileName, effect.content) {
            vm.onIntent(ProfileIntent.CsvShareFailed)
        }

        is ProfileEffect.Notify -> {
            show(effect)
            if (effect.message is ProfileMessage.ImportDone) vm.onIntent(ProfileIntent.LandedCopyTold)
        }
    }
}

private fun ProfileViewModel.isClosed(): Boolean = !viewModelScope.isActive

private fun NavHostBindings.showFailureOf(result: FileSaveResult) {
    result.toProfileMessage()
        ?.let(ProfileEffect::Notify)
        ?.takeIf(ProfileEffect.Notify::isWorthReadingLater)
        ?.let(::show)
}

private fun NavHostBindings.show(notice: ProfileEffect.Notify) {
    showMessage(
        text = notice.message.toText(),
        tone = notice.message.tone(),
        isStillTrue = notice::isWorthReadingLater,
    )
}

private fun ProfileMessage.tone(): EmmSnackbarTone = when (this) {
    ProfileMessage.ExportFailed,
    ProfileMessage.ExportIncomplete,
    ProfileMessage.CsvExportFailed,
    ProfileMessage.ImportFailed,
    ProfileMessage.OperationInProgress,
    is ProfileMessage.BackupFailed,
    -> EmmSnackbarTone.Error

    ProfileMessage.ExportDone,
    is ProfileMessage.ImportDone,
    ProfileMessage.BackupDone,
    -> EmmSnackbarTone.Success
}

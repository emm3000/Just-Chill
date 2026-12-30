package com.emm.justchill.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.NavHostBindings
import kotlinx.coroutines.isActive

internal fun NavHostBindings.handle(effect: ProfileEffect, vm: ProfileViewModel) {
    when (effect) {
        is ProfileEffect.ShowError -> showMessage(effect.error.toUserMessage(), EmmSnackbarTone.Error)

        is ProfileEffect.ShowReadError ->
            showMessage(effect.error.toUserMessage(), EmmSnackbarTone.Error, isWorthReadingLater = false)

        is ProfileEffect.ExportReady ->
            saveFile(effect.fileName, effect.json, vm) { result: FileSaveResult ->
                vm.onIntent(ProfileIntent.ExportFinished(result))
            }

        ProfileEffect.PickCopy -> platform.requestImport { vm.onIntent(ProfileIntent.PickerClosed) }

        is ProfileEffect.CsvReady -> platform.shareCsv(effect.fileName, effect.content) {
            vm.onIntent(ProfileIntent.CsvShareFailed)
        }

        is ProfileEffect.Notify -> show(effect.message)
    }
}

internal fun NavHostBindings.saveFile(
    fileName: String,
    json: String,
    vm: ViewModel,
    onFinished: (FileSaveResult) -> Unit,
) {
    platform.requestExport(fileName, json) { result: FileSaveResult ->
        onFinished(result)
        val isPageClosed: Boolean = !vm.viewModelScope.isActive
        if (isPageClosed) result.toProfileMessage()?.takeIf(ProfileMessage::isWorthReadingLater)?.let(::show)
    }
}

internal fun NavHostBindings.show(message: ProfileMessage) {
    showMessage(text = message.toText(), tone = message.tone(), isWorthReadingLater = message.isWorthReadingLater())
}

private fun ProfileMessage.tone(): EmmSnackbarTone = when (this) {
    ProfileMessage.ExportFailed,
    ProfileMessage.ExportIncomplete,
    ProfileMessage.CsvExportFailed,
    ProfileMessage.ImportFailed,
    ProfileMessage.OperationInProgress,
    -> EmmSnackbarTone.Error

    ProfileMessage.ExportDone,
    is ProfileMessage.ImportDone,
    -> EmmSnackbarTone.Success
}

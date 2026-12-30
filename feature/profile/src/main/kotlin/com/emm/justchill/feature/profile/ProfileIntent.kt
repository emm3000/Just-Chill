package com.emm.justchill.feature.profile

import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.presentation.mvi.UiIntent
import com.emm.justchill.core.presentation.theme.ThemeChoice

sealed interface ProfileIntent : UiIntent {

    sealed interface CsvExport : ProfileIntent

    sealed interface DialogChange : ProfileIntent {
        val dialog: ProfileDialog
    }

    data class ScreenVisibilityChanged(val isShown: Boolean) : ProfileIntent
    data object ExportRequested : ProfileIntent
    data object CsvExportRequested : CsvExport
    data object CsvShareFailed : CsvExport
    data object CsvFailureShown : CsvExport
    data class ExportFinished(val result: FileSaveResult) : ProfileIntent

    data class ThemeChosen(val choice: ThemeChoice) : ProfileIntent

    data object ThemeClicked : DialogChange {
        override val dialog: ProfileDialog = ProfileDialog.Theme
    }

    data object ExportClicked : DialogChange {
        override val dialog: ProfileDialog = ProfileDialog.Export
    }

    data object DialogDismissed : DialogChange {
        override val dialog: ProfileDialog = ProfileDialog.None
    }
}

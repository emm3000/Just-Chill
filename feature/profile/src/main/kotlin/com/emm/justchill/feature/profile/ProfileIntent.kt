package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.transaction.TransactionsCsvScope
import com.emm.justchill.core.presentation.mvi.UiIntent
import com.emm.justchill.core.presentation.theme.ThemeChoice

sealed interface ProfileIntent : UiIntent {

    sealed interface CsvExport : ProfileIntent

    sealed interface DialogChange : ProfileIntent {
        val dialog: ProfileDialog
    }

    sealed interface ActionOfADialog : ProfileIntent

    data class ScreenVisibilityChanged(val isShown: Boolean) : ProfileIntent
    data object ExportRequested : ProfileIntent
    data class CsvExportRequested(val scope: TransactionsCsvScope) : CsvExport
    data class CsvShareFailed(val scope: TransactionsCsvScope) : CsvExport
    data object CsvFailureShown : CsvExport
    data class ExportFinished(val saved: Boolean) : ProfileIntent
    data class ImportJson(val json: String) : ProfileIntent
    data object SignOut : ActionOfADialog
    data object DeleteAccountConfirmed : ActionOfADialog

    data object BackUpNow : ActionOfADialog

    data object VerifyBackup : ActionOfADialog

    data object AcknowledgeBackupDestination : ActionOfADialog

    data class ThemeChosen(val choice: ThemeChoice) : ActionOfADialog

    data object ThemeClicked : DialogChange {
        override val dialog: ProfileDialog = ProfileDialog.Theme
    }

    data object ExportClicked : DialogChange {
        override val dialog: ProfileDialog = ProfileDialog.Export
    }

    data object DeleteAccountClicked : DialogChange {
        override val dialog: ProfileDialog = ProfileDialog.DeleteAccount
    }

    data object BackupClicked : DialogChange {
        override val dialog: ProfileDialog = ProfileDialog.Backup
    }

    data object IdentityClicked : DialogChange {
        override val dialog: ProfileDialog = ProfileDialog.Identity
    }

    data object ImportClicked : DialogChange {
        override val dialog: ProfileDialog = ProfileDialog.Import
    }

    data object DialogDismissed : DialogChange {
        override val dialog: ProfileDialog = ProfileDialog.None
    }
}

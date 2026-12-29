package com.emm.justchill.feature.profile

import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.presentation.mvi.UiIntent
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.feature.profile.replace.ReplaceFailure
import com.emm.justchill.feature.profile.replace.ReplaceStep

sealed interface ProfileIntent : UiIntent {

    sealed interface CsvExport : ProfileIntent

    sealed interface CloudCopyRead : ProfileIntent

    sealed interface ConsentWait : ProfileIntent

    sealed interface Replacement : ProfileIntent

    sealed interface AnswerToTheQuestion : Replacement {
        val step: ReplaceStep
        val op: ProfileOp
        val failure: ReplaceFailure
    }

    sealed interface DialogChange : ProfileIntent {
        val dialog: ProfileDialog
    }

    sealed interface ActionOfADialog : ProfileIntent

    data class ScreenVisibilityChanged(val isShown: Boolean) : ProfileIntent
    data object ExportRequested : ProfileIntent
    data object CsvExportRequested : CsvExport
    data object CsvShareFailed : CsvExport
    data object CsvFailureShown : CsvExport
    data class ExportFinished(val result: FileSaveResult) : ProfileIntent

    data object BringCopyClicked : Replacement
    data object PickerClosed : Replacement
    data class CopyPicked(val text: String) : Replacement
    data object LandedCopyTold : Replacement
    data class FileRefused(val reason: RefusedFile) : Replacement
    data object SavePhoneFirstClicked : AnswerToTheQuestion {
        override val step: ReplaceStep = ReplaceStep.SavingFirst
        override val op: ProfileOp = ProfileOp.Exporting
        override val failure: ReplaceFailure = ReplaceFailure.SaveFailed
    }
    data object ReplaceConfirmed : AnswerToTheQuestion {
        override val step: ReplaceStep = ReplaceStep.Replacing
        override val op: ProfileOp = ProfileOp.Importing
        override val failure: ReplaceFailure = ReplaceFailure.RestoreFailed
    }

    data object BackUpNow : ProfileIntent
    data object PageResumed : CloudCopyRead
    data object PagePaused : CloudCopyRead
    data object CloudCopyReadAgain : CloudCopyRead
    data object BackFromSignIn : ConsentWait
    data object PageCovered : ConsentWait
    data object ConsentReviewed : ProfileIntent

    data object ConsentGiven : ActionOfADialog

    data class ThemeChosen(val choice: ThemeChoice) : ActionOfADialog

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

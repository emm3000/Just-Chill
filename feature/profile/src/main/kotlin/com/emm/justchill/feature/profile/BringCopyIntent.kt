package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.presentation.mvi.UiIntent
import com.emm.justchill.feature.profile.replace.ReplaceFailure
import com.emm.justchill.feature.profile.replace.ReplaceStep

sealed interface BringCopyIntent : UiIntent {

    sealed interface AnswerToTheQuestion : BringCopyIntent {
        val step: ReplaceStep
        val failure: ReplaceFailure
    }

    data class ScreenVisibilityChanged(val isShown: Boolean) : BringCopyIntent
    data object SearchDriveClicked : BringCopyIntent
    data object GoogleClosed : BringCopyIntent
    data class DriveCopyChosen(val copy: DriveCopy) : BringCopyIntent
    data object ChooseFileClicked : BringCopyIntent
    data object PickerClosed : BringCopyIntent
    data class FilePicked(val text: String) : BringCopyIntent
    data class FileRefused(val reason: RefusedFile) : BringCopyIntent
    data object SheetDismissed : BringCopyIntent
    data class PhoneFileFinished(val result: FileSaveResult) : BringCopyIntent

    data object SavePhoneFirstClicked : AnswerToTheQuestion {
        override val step: ReplaceStep = ReplaceStep.SavingFirst
        override val failure: ReplaceFailure = ReplaceFailure.SaveFailed
    }

    data object ReplaceConfirmed : AnswerToTheQuestion {
        override val step: ReplaceStep = ReplaceStep.Replacing
        override val failure: ReplaceFailure = ReplaceFailure.RestoreFailed
    }
}

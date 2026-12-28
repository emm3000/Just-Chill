package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.presentation.mvi.UiIntent
import com.emm.justchill.feature.profile.replace.ReplaceFailure
import com.emm.justchill.feature.profile.replace.ReplaceStep

sealed interface ChooseCopyIntent : UiIntent {

    sealed interface AnswerToTheQuestion : ChooseCopyIntent {
        val step: ReplaceStep
        val failure: ReplaceFailure
    }

    data object PageShown : ChooseCopyIntent
    data object ReadAgainClicked : ChooseCopyIntent
    data class CopyChosen(val copy: CloudSnapshot) : ChooseCopyIntent
    data object SheetDismissed : ChooseCopyIntent
    data class ExportFinished(val result: FileSaveResult) : ChooseCopyIntent

    data object SavePhoneFirstClicked : AnswerToTheQuestion {
        override val step: ReplaceStep = ReplaceStep.SavingFirst
        override val failure: ReplaceFailure = ReplaceFailure.SaveFailed
    }

    data object ReplaceConfirmed : AnswerToTheQuestion {
        override val step: ReplaceStep = ReplaceStep.Replacing
        override val failure: ReplaceFailure = ReplaceFailure.RestoreFailed
    }

    data object KeepPhoneClicked : ChooseCopyIntent
    data object ConsentGiven : ChooseCopyIntent
    data object ConsentPostponed : ChooseCopyIntent
}

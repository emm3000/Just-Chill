package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.mvi.UiEffect
import com.emm.justchill.feature.profile.replace.LandedCopy

sealed interface ProfileEffect : UiEffect {
    data class ShowError(val error: DomainException) : ProfileEffect
    data class ShowReadError(val error: DomainException) : ProfileEffect
    data class Notify(val message: ProfileMessage) : ProfileEffect
    data object PickCopy : ProfileEffect
    data object OfferCopies : ProfileEffect
    data class ExportReady(val fileName: String, val json: String) : ProfileEffect
    data class CsvReady(val fileName: String, val content: String) : ProfileEffect
}

internal val ProfileEffect.isAboutTheCopy: Boolean
    get() = when (this) {
        ProfileEffect.PickCopy, is ProfileEffect.ExportReady -> true

        is ProfileEffect.Notify -> message !is ProfileMessage.Backup

        is ProfileEffect.ShowError,
        is ProfileEffect.ShowReadError,
        ProfileEffect.OfferCopies,
        is ProfileEffect.CsvReady,
        -> false
    }

sealed interface ProfileMessage {

    sealed interface Backup : ProfileMessage

    data object ExportDone : ProfileMessage
    data object ExportFailed : ProfileMessage
    data object ExportIncomplete : ProfileMessage
    data object CsvExportFailed : ProfileMessage
    data class ImportDone(val copy: LandedCopy) : ProfileMessage
    data object ImportFailed : ProfileMessage
    data object OperationInProgress : ProfileMessage

    data object BackupDone : Backup
    data class BackupFailed(val reason: BackupFailureReason) : Backup
}

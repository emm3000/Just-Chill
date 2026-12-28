package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.auth.SignOutResult
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupVerification
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionsCsvScope
import com.emm.justchill.core.presentation.mvi.UiEffect

private val nothingMakesItFalse: () -> Boolean = { true }

sealed interface ProfileEffect : UiEffect {
    data class ShowError(val error: DomainException) : ProfileEffect
    data class ShowReadError(val error: DomainException) : ProfileEffect
    data class Notify(val message: ProfileMessage, val isStillTrue: () -> Boolean = nothingMakesItFalse) :
        ProfileEffect
    data class ExportReady(val fileName: String, val json: String) : ProfileEffect
    data class CsvReady(val scope: TransactionsCsvScope, val fileName: String, val content: String) : ProfileEffect
}

sealed interface ProfileMessage {

    sealed interface Backup : ProfileMessage

    data object SessionClosed : ProfileMessage
    data object SessionClosedLocallyOnly : ProfileMessage
    data object AccountDeleted : ProfileMessage
    data object ExportDone : ProfileMessage
    data object ExportFailed : ProfileMessage
    data object ExportIncomplete : ProfileMessage
    data object CsvExportFailed : ProfileMessage
    data class ImportDone(val transactions: Int, val recurring: Int, val loans: Int, val loanPayments: Int) :
        ProfileMessage
    data object ImportFailed : ProfileMessage
    data object OperationInProgress : ProfileMessage

    data object BackupDone : Backup
    data class BackupFailed(val reason: BackupFailureReason) : Backup
    data object BackupNeedsAccount : Backup
    data object BackupNeedsDisclosure : Backup
    data class BackupVerified(val snapshot: BackupVerification.Verified) : Backup
    data class BackupNotVerified(val pairsInspected: Int) : Backup
    data object BackupVerifyFailed : Backup
}

internal fun SignOutResult.toProfileMessage(): ProfileMessage = when (this) {
    SignOutResult.Revoked -> ProfileMessage.SessionClosed
    SignOutResult.LocalOnly -> ProfileMessage.SessionClosedLocallyOnly
}

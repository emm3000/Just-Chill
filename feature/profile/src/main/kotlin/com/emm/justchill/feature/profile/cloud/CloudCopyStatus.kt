package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason

sealed interface CloudCopyStatus {

    data object Loading : CloudCopyStatus

    data object NeedsAccount : CloudCopyStatus

    data object ConsentPending : CloudCopyStatus

    data object AwaitingDecision : CloudCopyStatus

    data object Uploading : CloudCopyStatus

    data object NothingToCopy : CloudCopyStatus

    data object NotMadeYet : CloudCopyStatus

    data object Unreadable : CloudCopyStatus

    data class Failed(val reason: BackupFailureReason?, val earlier: EarlierCopy) : CloudCopyStatus

    data class Stale(val moment: CopyMoment) : CloudCopyStatus

    data class UpToDate(val moment: CopyMoment, val hasSomethingToCopy: Boolean) : CloudCopyStatus

    data class BroughtBack(val moment: CopyMoment, val hasSomethingToCopy: Boolean) : CloudCopyStatus
}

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

    sealed interface OfTheLastCopy : CloudCopyStatus {
        val moment: CopyMoment
    }

    data class Stale(override val moment: CopyMoment) : OfTheLastCopy

    data class TakenByAnotherPhone(override val moment: CopyMoment) : OfTheLastCopy

    data class SharedWithAnotherPhone(override val moment: CopyMoment) : OfTheLastCopy

    data class NotConfirmed(override val moment: CopyMoment, val hasSomethingToCopy: Boolean) : OfTheLastCopy

    data class UpToDate(override val moment: CopyMoment, val hasSomethingToCopy: Boolean) : OfTheLastCopy

    data class BroughtBack(override val moment: CopyMoment, val hasSomethingToCopy: Boolean) : OfTheLastCopy
}

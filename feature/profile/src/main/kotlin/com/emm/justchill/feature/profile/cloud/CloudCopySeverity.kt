package com.emm.justchill.feature.profile.cloud

enum class CloudCopySeverity { Normal, Warning, Danger }

internal fun CloudCopyStatus.severity(): CloudCopySeverity = when (this) {
    CloudCopyStatus.Loading,
    CloudCopyStatus.NeedsAccount,
    CloudCopyStatus.Uploading,
    CloudCopyStatus.NothingToCopy,
    CloudCopyStatus.NotMadeYet,
    is CloudCopyStatus.UpToDate,
    is CloudCopyStatus.BroughtBack,
    -> CloudCopySeverity.Normal

    CloudCopyStatus.ConsentPending,
    CloudCopyStatus.AwaitingDecision,
    CloudCopyStatus.Unreadable,
    is CloudCopyStatus.Stale,
    -> CloudCopySeverity.Warning

    is CloudCopyStatus.Failed -> earlier.severityOfAFailure()
}

private fun EarlierCopy.severityOfAFailure(): CloudCopySeverity = when (this) {
    EarlierCopy.NoRecord -> CloudCopySeverity.Danger
    EarlierCopy.Unread -> CloudCopySeverity.Warning
    is EarlierCopy.LastKnown -> if (isStale) CloudCopySeverity.Danger else CloudCopySeverity.Warning
}

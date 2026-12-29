package com.emm.justchill.feature.profile.cloud

enum class CloudCopySeverity { Normal, Warning, Danger }

internal fun CloudCopyStatus.severity(): CloudCopySeverity = when (this) {
    CloudCopyStatus.Loading,
    CloudCopyStatus.NeedsAccount,
    CloudCopyStatus.Uploading,
    CloudCopyStatus.NothingToCopy,
    CloudCopyStatus.NotMadeYet,
    is CloudCopyStatus.NotConfirmed,
    is CloudCopyStatus.UpToDate,
    is CloudCopyStatus.BroughtBack,
    -> CloudCopySeverity.Normal

    CloudCopyStatus.ConsentPending,
    CloudCopyStatus.AwaitingDecision,
    CloudCopyStatus.Unreadable,
    is CloudCopyStatus.TakenByAnotherPhone,
    is CloudCopyStatus.SharedWithAnotherPhone,
    is CloudCopyStatus.Stale,
    -> CloudCopySeverity.Warning

    is CloudCopyStatus.Failed -> earlier.severityOfAFailure()
}

private fun EarlierCopy.severityOfAFailure(): CloudCopySeverity = when (this) {
    EarlierCopy.NoRecord, EarlierCopy.TakenByAnotherPhone -> CloudCopySeverity.Danger
    EarlierCopy.Unread -> CloudCopySeverity.Warning
    is EarlierCopy.NotConfirmed -> severityOfItsAge(isStale)
    is EarlierCopy.Kept -> severityOfItsAge(isStale)
}

private fun severityOfItsAge(isStale: Boolean): CloudCopySeverity =
    if (isStale) CloudCopySeverity.Danger else CloudCopySeverity.Warning

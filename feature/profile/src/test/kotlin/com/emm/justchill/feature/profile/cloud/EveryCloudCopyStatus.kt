package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason

internal val everyCloudCopyStatus: List<CloudCopyStatus> = listOf(
    CloudCopyStatus.Loading,
    CloudCopyStatus.NeedsAccount,
    CloudCopyStatus.ConsentPending,
    CloudCopyStatus.AwaitingDecision,
    CloudCopyStatus.Uploading,
    CloudCopyStatus.NothingToCopy,
    CloudCopyStatus.NotMadeYet,
    CloudCopyStatus.Unreadable,
    CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.NoRecord),
    CloudCopyStatus.Failed(BackupFailureReason.Unauthorized, EarlierCopy.Unread),
    CloudCopyStatus.Failed(null, EarlierCopy.LastKnown(momentOn(day = 26), isStale = false)),
    CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.LastKnown(momentOn(day = 15), isStale = true)),
    CloudCopyStatus.Stale(momentOn(day = 15)),
    CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = true),
    CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = false),
    CloudCopyStatus.BroughtBack(momentOn(day = 20), hasSomethingToCopy = true),
    CloudCopyStatus.BroughtBack(momentOn(day = 20), hasSomethingToCopy = false),
)

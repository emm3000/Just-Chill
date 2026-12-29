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
    CloudCopyStatus.Failed(null, EarlierCopy.Kept(momentOn(day = 26), isStale = false)),
    CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.Kept(momentOn(day = 15), isStale = true)),
    CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.NotConfirmed(momentOn(day = 26), isStale = false)),
    CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.TakenByAnotherPhone),
    CloudCopyStatus.Stale(momentOn(day = 15)),
    CloudCopyStatus.TakenByAnotherPhone(momentOn(day = 26)),
    CloudCopyStatus.SharedWithAnotherPhone(momentOn(day = 27)),
    CloudCopyStatus.NotConfirmed(momentOn(day = 27), hasSomethingToCopy = true),
    CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = true),
    CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = false),
    CloudCopyStatus.BroughtBack(momentOn(day = 20), hasSomethingToCopy = true),
    CloudCopyStatus.BroughtBack(momentOn(day = 20), hasSomethingToCopy = false),
)

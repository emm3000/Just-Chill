package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

private val WAIT_AFTER_A_REPEATED_FAILURE: Duration = 1.hours

internal fun BackupFailureState.waitBeforeTheNextTry(): Duration = when (lastReason) {
    BackupFailureReason.Network,
    BackupFailureReason.Busy,
    null,
    -> Duration.ZERO

    BackupFailureReason.Serialization,
    BackupFailureReason.RemoteRejected,
    BackupFailureReason.Unauthorized,
    BackupFailureReason.Unverified,
    BackupFailureReason.LocalDatabase,
    BackupFailureReason.Unknown,
    -> if (consecutiveFailures > 1) WAIT_AFTER_A_REPEATED_FAILURE else Duration.ZERO
}

internal fun isRetryDue(notBefore: Instant, now: Instant): Boolean {
    val left: Duration = notBefore - now
    val isClockSetBack: Boolean = left > WAIT_AFTER_A_REPEATED_FAILURE
    return left <= Duration.ZERO || isClockSetBack
}

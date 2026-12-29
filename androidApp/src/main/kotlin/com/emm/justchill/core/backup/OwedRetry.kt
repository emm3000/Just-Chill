package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

private val WAIT_AFTER_A_REPEATED_REFUSAL: Duration = 1.hours

internal data class OwedRetry(val notBefore: Instant, val refusals: Int) {

    fun isDue(now: Instant): Boolean {
        val left: Duration = notBefore - now
        val isClockSetBack: Boolean = left > WAIT_AFTER_A_REPEATED_REFUSAL
        return left <= Duration.ZERO || isClockSetBack
    }
}

internal fun OwedRetry?.afterAFailure(reason: BackupFailureReason, now: Instant): OwedRetry {
    val refusalsBefore: Int = this?.refusals ?: 0
    if (!reason.isRefusal()) return OwedRetry(notBefore = now, refusals = refusalsBefore)
    val wait: Duration = if (refusalsBefore > 0) WAIT_AFTER_A_REPEATED_REFUSAL else Duration.ZERO
    return OwedRetry(notBefore = now + wait, refusals = refusalsBefore + 1)
}

private fun BackupFailureReason.isRefusal(): Boolean = when (this) {
    BackupFailureReason.Network,
    BackupFailureReason.Busy,
    -> false

    BackupFailureReason.Serialization,
    BackupFailureReason.RemoteRejected,
    BackupFailureReason.Unauthorized,
    BackupFailureReason.Unverified,
    BackupFailureReason.LocalDatabase,
    BackupFailureReason.Unknown,
    -> true
}

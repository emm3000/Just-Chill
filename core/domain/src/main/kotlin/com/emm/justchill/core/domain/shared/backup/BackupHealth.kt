package com.emm.justchill.core.domain.shared.backup

data class BackupHealth(
    val mark: BackupMark?,
    val consecutiveFailures: Int,
    val lastFailureReason: BackupFailureReason?,
    val canUploadToDestination: Boolean,
    val isAwaitingCopyDecision: Boolean,
) {
    fun hasSnapshotNewerThan(earlier: BackupHealth): Boolean = mark != null && mark != earlier.mark

    companion object {
        val None = BackupHealth(
            mark = null,
            consecutiveFailures = 0,
            lastFailureReason = null,
            canUploadToDestination = false,
            isAwaitingCopyDecision = false,
        )
    }
}

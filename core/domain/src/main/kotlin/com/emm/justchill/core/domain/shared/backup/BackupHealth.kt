package com.emm.justchill.core.domain.shared.backup

data class BackupHealth(
    val lastSuccessfulBackupAt: Long?,
    val consecutiveFailures: Int,
    val lastFailureReason: BackupFailureReason?,
    val canUploadToDestination: Boolean,
) {
    fun hasSnapshotNewerThan(earlier: BackupHealth): Boolean =
        lastSuccessfulBackupAt != null && lastSuccessfulBackupAt != earlier.lastSuccessfulBackupAt

    companion object {
        val None = BackupHealth(
            lastSuccessfulBackupAt = null,
            consecutiveFailures = 0,
            lastFailureReason = null,
            canUploadToDestination = false,
        )
    }
}

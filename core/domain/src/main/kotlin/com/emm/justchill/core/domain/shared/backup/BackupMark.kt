package com.emm.justchill.core.domain.shared.backup

data class BackupMark(val snapshotTakenAt: Long, val recordedAt: Long, val holdsWholeLedger: Boolean) {

    companion object {
        fun uploadedAt(takenAt: Long): BackupMark =
            BackupMark(snapshotTakenAt = takenAt, recordedAt = takenAt, holdsWholeLedger = true)
    }
}

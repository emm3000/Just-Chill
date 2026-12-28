package com.emm.justchill.core.domain.shared.backup

sealed interface SnapshotFile {

    data class Copy(val snapshot: DatedSnapshot) : SnapshotFile

    data object Empty : SnapshotFile

    data object NotACopy : SnapshotFile

    data object Damaged : SnapshotFile

    data object FromANewerApp : SnapshotFile

    data object TooLarge : SnapshotFile
}

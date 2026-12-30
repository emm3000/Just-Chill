package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.SnapshotStore

internal class FileCopies(private val store: SnapshotStore) : BackupRepository by DefaultBackupRepository(store) {

    suspend fun restore(json: String): ImportStats =
        store.replaceAllWith(DefaultSnapshotReader().read(json).content)

    suspend fun latestLocalChangeAt(): Long? = store.latestLocalChangeAt()
}

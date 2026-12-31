package com.emm.justchill.core.domain.shared.backup

interface SnapshotStore : LiveLedger {

    suspend fun restore(snapshot: LocalSnapshot, replacing: LocalSnapshot): ImportStats?

    suspend fun latestLocalChangeAt(): Long?
}

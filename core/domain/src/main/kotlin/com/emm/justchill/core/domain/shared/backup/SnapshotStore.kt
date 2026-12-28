package com.emm.justchill.core.domain.shared.backup

import kotlinx.coroutines.flow.Flow

interface SnapshotStore : LiveLedger {

    suspend fun restore(snapshot: LocalSnapshot): RestoredLedger

    suspend fun restore(snapshot: LocalSnapshot, replacing: LocalSnapshot): RestoredLedger?

    suspend fun latestLocalChangeAt(): Long?

    fun observeLatestLocalChangeAt(): Flow<Long?>
}

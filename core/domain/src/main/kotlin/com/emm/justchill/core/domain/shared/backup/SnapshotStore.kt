package com.emm.justchill.core.domain.shared.backup

import kotlin.time.Instant

interface SnapshotStore : LiveLedger {

    suspend fun restore(snapshot: LocalSnapshot, replacing: LocalSnapshot): ImportStats?

    suspend fun latestLocalChangeAt(): Long?

    suspend fun oldestChangeNotCopied(lastReading: Instant?): Instant?
}

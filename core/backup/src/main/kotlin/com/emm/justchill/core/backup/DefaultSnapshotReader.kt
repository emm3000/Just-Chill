package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.shared.ioDispatcher
import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotReader
import kotlinx.coroutines.withContext
import kotlin.time.Instant

class DefaultSnapshotReader : SnapshotReader {

    override suspend fun read(json: String): DatedSnapshot = withContext(ioDispatcher) {
        val decoded: DecodedBackup = decodeBackupPayload(json)
        DatedSnapshot(
            exportedAt = Instant.fromEpochMilliseconds(decoded.payload.exportedAt),
            content = decoded.toLocalSnapshot(),
        )
    }
}

package com.emm.justchill.shell

import com.emm.justchill.core.domain.shared.backup.BackupRepository
import kotlinx.coroutines.CompletableDeferred

internal class FakeBackupRepository : BackupRepository {

    private var export: CompletableDeferred<String> = CompletableDeferred()

    fun finishExport(json: String) {
        export.complete(json)
    }

    fun failExport(cause: Exception) {
        export.completeExceptionally(cause)
    }

    override suspend fun exportToJson(exportedAt: Long, appVersion: String): String = try {
        export.await()
    } finally {
        export = CompletableDeferred()
    }
}

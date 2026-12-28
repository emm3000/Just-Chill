package com.emm.justchill.shell

import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.ImportStats
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal class FakeBackupRepository : BackupRepository {

    val imported: MutableList<String> = mutableListOf()

    private var importing: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    private var export: CompletableDeferred<String> = CompletableDeferred()

    fun finishExport(json: String) {
        export.complete(json)
    }

    fun failExport(cause: Exception) {
        export.completeExceptionally(cause)
    }

    fun holdTheNextImport() {
        importing = CompletableDeferred()
    }

    fun failImport(cause: Exception) {
        importing.completeExceptionally(cause)
    }

    override suspend fun exportToJson(exportedAt: Long, appVersion: String): String = try {
        export.await()
    } finally {
        export = CompletableDeferred()
    }

    override suspend fun importFromJson(json: String): ImportStats {
        importing.await()
        imported += json
        return ImportStats(
            accounts = 0,
            categories = 0,
            transactions = 0,
            recurring = 0,
            loans = 0,
            loanPayments = 0,
            monthlyLimits = 0,
        )
    }

    override suspend fun latestLocalChangeAt(): Long? = null

    override fun observeLatestLocalChangeAt(): Flow<Long?> = flowOf(null)
}

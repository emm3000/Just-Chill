package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.coroutines.CancellationException

internal class RetentionAfterUpload(private val pruner: BackupPruner, private val logger: DiagnosticsLogger) {

    @Suppress("TooGenericExceptionCaught")
    suspend fun prune() {
        try {
            val failed: List<String> = pruner.prune().failedDeletes
            if (failed.isNotEmpty()) {
                logger.warn("backup prune could not delete ${failed.size} object(s)")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn(
                "backup prune failed after a verified upload: ${e::class.simpleName}. " +
                    "The snapshot is stored and recorded; only retention was skipped.",
                e,
            )
        }
    }
}

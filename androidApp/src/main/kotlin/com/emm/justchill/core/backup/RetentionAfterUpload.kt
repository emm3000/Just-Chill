package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupPruneReport
import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.coroutines.CancellationException
import kotlin.time.Instant

internal class RetentionAfterUpload(
    private val pruner: BackupPruner,
    private val anotherPhone: AnotherPhone,
    private val account: SignedInAccount,
    private val logger: DiagnosticsLogger,
) {

    suspend fun prune(userId: String, uploadedAt: Instant) {
        val found: List<Instant>? = pruner.pruneOrWarn(logger)
        if (found != null && account.userId == userId) anotherPhone.lookIn(found, userId, uploadedAt)
    }
}

@Suppress("TooGenericExceptionCaught")
private suspend fun BackupPruner.pruneOrWarn(logger: DiagnosticsLogger): List<Instant>? {
    try {
        val report: BackupPruneReport = prune()
        val failed: List<String> = report.failedDeletes
        if (failed.isNotEmpty()) {
            logger.warn("backup prune could not delete ${failed.size} object(s)")
        }
        return report.foundTakenAt
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logger.warn(
            "backup prune failed after a verified upload: ${e::class.simpleName}. " +
                "The snapshot is stored and recorded; only retention was skipped.",
            e,
        )
        return null
    }
}

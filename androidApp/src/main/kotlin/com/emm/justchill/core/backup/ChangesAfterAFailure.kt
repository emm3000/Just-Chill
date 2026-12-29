package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

internal class ChangesAfterAFailure(
    private val backupRepository: BackupRepository,
    private val record: BackupRecord,
    private val logger: DiagnosticsLogger,
) {

    operator fun invoke(userId: String): Flow<Unit> = backupRepository.observeLatestLocalChangeAt()
        .distinctUntilChanged()
        .drop(1)
        .filter { record.owedRetryUnlessDeleting(userId) != null }
        .map { }
        .catch { e: Throwable ->
            if (e is CancellationException) throw e
            logger.warn(
                "backup stopped following the changes of the ledger; a copy that failed is tried again only when " +
                    "the app leaves or comes back",
                e,
            )
        }
}

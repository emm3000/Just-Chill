package com.emm.justchill.core.domain.auth

import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupEraser
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.coroutines.CancellationException

class DeleteUserAccountUseCase(
    private val authRepository: AuthRepository,
    private val backupEraser: BackupEraser,
    private val backupMetadataStore: BackupMetadataStore,
    private val remoteWriteMutex: RemoteWriteMutex,
    private val logger: DiagnosticsLogger,
) {
    suspend operator fun invoke() = remoteWriteMutex.withLock {
        val userId: String = withStepLogging("session resolve") { authRepository.settledUserId() }

        withStepLogging("backup erase") { backupEraser.eraseOwnedBackups(userId) }

        withStepLogging("backup metadata clear") { backupMetadataStore.clear(userId) }

        withStepLogging("remote delete") { authRepository.deleteAccount() }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun <T> withStepLogging(step: String, block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        logger.warn("Account deletion failed at step: $step", e)
        throw e
    }
}

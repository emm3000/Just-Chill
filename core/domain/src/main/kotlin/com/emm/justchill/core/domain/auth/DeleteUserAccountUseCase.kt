package com.emm.justchill.core.domain.auth

import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupEraser
import com.emm.justchill.core.domain.shared.backup.BackupRecordEraser
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.coroutines.CancellationException

class DeleteUserAccountUseCase(
    private val authRepository: AuthRepository,
    private val backupEraser: BackupEraser,
    private val backupRecordEraser: BackupRecordEraser,
    private val remoteWriteMutex: RemoteWriteMutex,
    private val logger: DiagnosticsLogger,
) {
    suspend operator fun invoke() = remoteWriteMutex.withLock {
        val userId: String = withStepLogging("session resolve") { authRepository.settledUserId() }

        withStepLogging("backup erase") { eraseBackups(userId) }

        withStepLogging("backup metadata clear") { backupRecordEraser.forget(userId) }

        withStepLogging("remote delete") { deleteIdentityWithoutBackups() }
    }

    private suspend fun eraseBackups(userId: String) = try {
        backupEraser.eraseOwnedBackups(userId)
    } catch (e: DomainException.BackupsNotErased) {
        if (e.hasErasedSome) backupRecordEraser.forgetMark(userId)
        throw e
    }

    private suspend fun deleteIdentityWithoutBackups() = try {
        authRepository.deleteAccount()
    } catch (e: DomainException) {
        throw DomainException.IdentityNotDeleted(e)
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

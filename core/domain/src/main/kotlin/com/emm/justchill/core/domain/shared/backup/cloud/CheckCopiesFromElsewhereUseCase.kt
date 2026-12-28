package com.emm.justchill.core.domain.shared.backup.cloud

import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.settledUserId
import com.emm.justchill.core.domain.shared.backup.BackupMarkReader

class CheckCopiesFromElsewhereUseCase(
    private val authRepository: AuthRepository,
    private val backupMarkReader: BackupMarkReader,
    private val cloudSnapshots: CloudSnapshots,
) {

    suspend operator fun invoke(): Boolean {
        val userId: String = authRepository.settledUserId()
        val hasMadeOrBroughtBackOne: Boolean = backupMarkReader.mark(userId) != null
        return !hasMadeOrBroughtBackOne && cloudSnapshots.newestFirst().isNotEmpty()
    }
}

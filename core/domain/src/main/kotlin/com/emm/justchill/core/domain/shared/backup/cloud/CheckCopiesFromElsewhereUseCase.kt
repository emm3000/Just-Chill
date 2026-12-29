package com.emm.justchill.core.domain.shared.backup.cloud

import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.settledUserId

class CheckCopiesFromElsewhereUseCase(
    private val authRepository: AuthRepository,
    private val undecidedCopies: UndecidedCopies,
) {

    suspend operator fun invoke(): Boolean = undecidedCopies.isAnyFor(authRepository.settledUserId())
}

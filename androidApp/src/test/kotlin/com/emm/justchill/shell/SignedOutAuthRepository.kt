package com.emm.justchill.shell

import com.emm.justchill.core.backup.SignedInAuthRepository
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal class SignedOutAuthRepository : AuthRepository by SignedInAuthRepository() {

    override val sessionStatus: Flow<SessionStatus> = flowOf(SessionStatus.NotAuthenticated)
}

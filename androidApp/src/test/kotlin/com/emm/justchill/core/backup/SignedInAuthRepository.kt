package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.auth.SignOutResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal class SignedInAuthRepository : AuthRepository {

    private val user = AuthUser(userId = "ana", email = "ana@example.com")

    override val sessionStatus: Flow<SessionStatus> = flowOf(SessionStatus.Authenticated(user))

    override suspend fun signIn(email: String, password: String): AuthUser = user

    override suspend fun signUp(email: String, password: String): AuthUser = user

    override suspend fun signOut(): SignOutResult = SignOutResult.Revoked

    override suspend fun signInWithGoogle(idToken: String, rawNonce: String): AuthUser = user

    override suspend fun deleteAccount() = Unit

    override suspend fun resendConfirmationEmail(email: String) = Unit
}

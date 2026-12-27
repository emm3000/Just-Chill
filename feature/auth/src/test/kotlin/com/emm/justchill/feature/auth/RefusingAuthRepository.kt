package com.emm.justchill.feature.auth

import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.auth.SignOutResult
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal class RefusingAuthRepository(private val refusal: DomainException) : AuthRepository {

    var isRefusing: Boolean = true

    override val sessionStatus: Flow<SessionStatus> = flowOf(SessionStatus.NotAuthenticated)

    override suspend fun signIn(email: String, password: String): AuthUser = signedInUnlessRefusing()

    override suspend fun signUp(email: String, password: String): AuthUser? = throw refusal

    override suspend fun signOut(): SignOutResult = throw refusal

    override suspend fun signInWithGoogle(idToken: String, rawNonce: String): AuthUser = signedInUnlessRefusing()

    override suspend fun deleteAccount(): Unit = throw refusal

    override suspend fun resendConfirmationEmail(email: String): Unit = throw refusal

    private fun signedInUnlessRefusing(): AuthUser {
        if (isRefusing) throw refusal
        return AuthUser(userId = "ana", email = "ana@ejemplo.com")
    }
}

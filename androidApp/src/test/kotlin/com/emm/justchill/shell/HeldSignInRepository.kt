package com.emm.justchill.shell

import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.auth.SignOutResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal class HeldSignInRepository : AuthRepository {

    private val user = AuthUser(userId = "ana", email = "ana@example.com")
    private val answer: CompletableDeferred<Unit> = CompletableDeferred()
    private val session: MutableStateFlow<SessionStatus> = MutableStateFlow(SessionStatus.NotAuthenticated)

    override val sessionStatus: StateFlow<SessionStatus> = session

    var isSignInAsked: Boolean = false
        private set

    fun answerSignIn() {
        answer.complete(Unit)
    }

    override suspend fun signIn(email: String, password: String): AuthUser {
        isSignInAsked = true
        answer.await()
        session.value = SessionStatus.Authenticated(user)
        return user
    }

    override suspend fun signUp(email: String, password: String): AuthUser = user

    override suspend fun signOut(): SignOutResult = SignOutResult.Revoked

    override suspend fun signInWithGoogle(idToken: String, rawNonce: String): AuthUser = user

    override suspend fun deleteAccount() = Unit

    override suspend fun resendConfirmationEmail(email: String) = Unit
}

package com.emm.justchill.feature.profile.identity

import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.auth.SignOutResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

internal val ana: SessionStatus = SessionStatus.Authenticated(AuthUser(userId = "ana", email = "ana@example.com"))

internal class FakeAuthRepository(session: SessionStatus = ana) : AuthRepository {

    override val sessionStatus: MutableStateFlow<SessionStatus> = MutableStateFlow(session)

    val signOutAnswer: CompletableDeferred<SignOutResult> = CompletableDeferred()
    var deletionAnswer: CompletableDeferred<Unit> = CompletableDeferred()
    var signOutsAsked: Int = 0
        private set
    var deletionsAsked: Int = 0
        private set

    override suspend fun signOut(): SignOutResult {
        signOutsAsked++
        val result: SignOutResult = signOutAnswer.await()
        sessionStatus.value = SessionStatus.NotAuthenticated
        return result
    }

    override suspend fun deleteAccount() {
        deletionsAsked++
        deletionAnswer.await()
        sessionStatus.value = SessionStatus.NotAuthenticated
    }

    override suspend fun signIn(email: String, password: String): AuthUser = refuse()

    override suspend fun signUp(email: String, password: String): AuthUser = refuse()

    override suspend fun signInWithGoogle(idToken: String, rawNonce: String): AuthUser = refuse()

    override suspend fun resendConfirmationEmail(email: String): Unit = refuse()

    private fun refuse(): Nothing = error("Ajustes never signs in by itself")
}

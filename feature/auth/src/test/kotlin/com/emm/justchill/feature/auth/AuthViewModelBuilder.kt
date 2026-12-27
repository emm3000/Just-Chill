package com.emm.justchill.feature.auth

import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.ResendConfirmationEmailUseCase
import com.emm.justchill.core.domain.auth.SignInUseCase
import com.emm.justchill.core.domain.auth.SignInWithGoogleUseCase
import com.emm.justchill.core.domain.auth.SignUpUseCase

internal fun buildAuthViewModel(
    repository: AuthRepository,
    answerGoogle: suspend () -> GoogleSignInResult = { GoogleSignInResult.Cancelled },
): AuthViewModel = AuthViewModel(
    signIn = SignInUseCase(repository),
    signUp = SignUpUseCase(repository),
    signInWithGoogle = SignInWithGoogleUseCase(repository),
    resendConfirmationEmail = ResendConfirmationEmailUseCase(repository),
    googleServerClientId = "test-client-id",
    googleSignInLauncher = FakeGoogleSignInLauncher(answerGoogle),
)

private class FakeGoogleSignInLauncher(private val answer: suspend () -> GoogleSignInResult) :
    GoogleSignInLauncher {
    override suspend fun signIn(serverClientId: String): GoogleSignInResult = answer()
}

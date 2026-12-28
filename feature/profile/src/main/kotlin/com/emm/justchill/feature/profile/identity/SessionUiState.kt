package com.emm.justchill.feature.profile.identity

import com.emm.justchill.core.domain.auth.SessionStatus

sealed interface SessionUiState {
    data object Initializing : SessionUiState
    data object SignedOut : SessionUiState
    data class SignedIn(val email: String?) : SessionUiState
}

internal fun SessionStatus.toSessionUiState(): SessionUiState = when (this) {
    is SessionStatus.Authenticated -> SessionUiState.SignedIn(user.email)
    SessionStatus.NotAuthenticated -> SessionUiState.SignedOut
    SessionStatus.Initializing -> SessionUiState.Initializing
}

internal val SessionUiState.identityLabel: String
    get() = (this as? SessionUiState.SignedIn)?.email ?: "Tu cuenta"

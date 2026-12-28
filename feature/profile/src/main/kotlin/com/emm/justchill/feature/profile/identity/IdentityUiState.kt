package com.emm.justchill.feature.profile.identity

import com.emm.justchill.core.presentation.mvi.UiState

data class IdentityUiState(
    val session: SessionUiState = SessionUiState.Initializing,
    val operation: IdentityOperation = IdentityOperation.None,
) : UiState {

    val isBusy: Boolean
        get() = when (operation) {
            IdentityOperation.None -> false
            IdentityOperation.SigningOut -> true
            is IdentityOperation.Deletion -> operation.isRunning
        }

    val signOutLine: String
        get() = if (operation == IdentityOperation.SigningOut) {
            "Cerrando sesión…"
        } else {
            "Tus datos siguen aquí, pero ya no se copian"
        }
}

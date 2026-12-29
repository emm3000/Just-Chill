package com.emm.justchill.feature.profile.identity

import com.emm.justchill.core.presentation.mvi.UiState

data class IdentityUiState(
    val session: SessionUiState = SessionUiState.Initializing,
    val operation: IdentityOperation = IdentityOperation.None,
    val isCloudBackupAvailable: Boolean = false,
) : UiState {

    val isBusy: Boolean
        get() = when (operation) {
            IdentityOperation.None -> false
            IdentityOperation.SigningOut -> true
            is IdentityOperation.Deletion -> operation.isRunning
        }

    val signOutLine: String
        get() = when {
            operation == IdentityOperation.SigningOut -> "Cerrando sesión…"
            isCloudBackupAvailable -> "Tus datos siguen aquí, pero ya no se copian"
            else -> "Tus datos siguen en este teléfono"
        }
}

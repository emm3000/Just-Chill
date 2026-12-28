package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.feature.profile.identity.SessionUiState

data class CloudCopyUiState(
    val session: SessionUiState = SessionUiState.Initializing,
    val status: CloudCopyStatus = CloudCopyStatus.Loading,
    val isAskingConsent: Boolean = false,
    val isLookingForCopies: Boolean = false,
) : UiState {

    val hasDestination: Boolean
        get() = session is SessionUiState.SignedIn &&
            status != CloudCopyStatus.ConsentPending &&
            status != CloudCopyStatus.NeedsAccount
}

internal fun CloudCopyUiState.withStatus(status: CloudCopyStatus): CloudCopyUiState =
    copy(status = status, isAskingConsent = isAskingConsent && status == CloudCopyStatus.ConsentPending)

internal fun CloudCopyUiState.askingConsent(): CloudCopyUiState =
    copy(isAskingConsent = status == CloudCopyStatus.ConsentPending)

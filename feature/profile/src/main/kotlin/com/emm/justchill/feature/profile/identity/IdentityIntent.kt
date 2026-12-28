package com.emm.justchill.feature.profile.identity

import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface IdentityIntent : UiIntent {
    data object SignOutClicked : IdentityIntent
    data object DeleteClicked : IdentityIntent
    data object DeleteConfirmed : IdentityIntent
    data object DeleteDismissed : IdentityIntent
}

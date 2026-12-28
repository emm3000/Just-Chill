package com.emm.justchill.feature.auth

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface AuthEffect : UiEffect {
    data object NavigateBack : AuthEffect
    data object OpenEmailApp : AuthEffect
}

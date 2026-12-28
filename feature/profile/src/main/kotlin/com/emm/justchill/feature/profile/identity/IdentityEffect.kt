package com.emm.justchill.feature.profile.identity

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface IdentityEffect : UiEffect {
    data class Tell(val notice: IdentityNotice) : IdentityEffect
    data class Leave(val notice: IdentityNotice?) : IdentityEffect
}

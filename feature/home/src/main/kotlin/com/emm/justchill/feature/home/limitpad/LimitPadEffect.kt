package com.emm.justchill.feature.home.limitpad

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface LimitPadEffect : UiEffect {
    data object NavigateBack : LimitPadEffect
}

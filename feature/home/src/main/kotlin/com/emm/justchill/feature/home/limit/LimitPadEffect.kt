package com.emm.justchill.feature.home.limit

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface LimitPadEffect : UiEffect {
    data object NavigateBack : LimitPadEffect
}

package com.emm.justchill.feature.home.limitpad

import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface LimitPadIntent : UiIntent {
    data object ScreenShown : LimitPadIntent
    data object RetryClicked : LimitPadIntent
    data class KeyPressed(val key: KeypadKey) : LimitPadIntent
    data object UseLimitClicked : LimitPadIntent
    data object RemoveLimitClicked : LimitPadIntent
}

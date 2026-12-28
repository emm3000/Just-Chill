package com.emm.justchill.feature.home

import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface HomeIntent : UiIntent {
    data object ScreenShown : HomeIntent
    data object RetryClicked : HomeIntent
}

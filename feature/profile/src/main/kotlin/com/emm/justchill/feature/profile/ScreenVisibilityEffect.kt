package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.UiIntent

@Composable
internal fun <I : UiIntent> ScreenVisibilityEffect(vm: MviViewModel<*, I, *>, toIntent: (Boolean) -> I) {
    DisposableEffect(vm) {
        vm.onIntent(toIntent(true))
        onDispose { vm.onIntent(toIntent(false)) }
    }
}

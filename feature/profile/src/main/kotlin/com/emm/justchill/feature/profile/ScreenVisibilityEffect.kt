package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

@Composable
internal fun ScreenVisibilityEffect(vm: ProfileViewModel) {
    DisposableEffect(vm) {
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))
        onDispose { vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false)) }
    }
}

package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

@Composable
internal fun ScreenVisibilityEffect(onChange: (Boolean) -> Unit) {
    val currentOnChange: (Boolean) -> Unit by rememberUpdatedState(onChange)
    DisposableEffect(Unit) {
        currentOnChange(true)
        onDispose { currentOnChange(false) }
    }
}

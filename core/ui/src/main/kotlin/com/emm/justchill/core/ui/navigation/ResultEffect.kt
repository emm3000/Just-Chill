package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

@Composable
fun <T : Any> ResultEffect(result: ScreenResult<T>, isMine: (T) -> Boolean = { true }, onResult: (T) -> Unit) {
    val currentOnResult: (T) -> Unit by rememberUpdatedState(onResult)
    val mine: T? = result.pending?.takeIf(isMine)

    LaunchedEffect(result, mine) {
        if (mine == null) return@LaunchedEffect
        currentOnResult(mine)
        result.clear()
    }
}

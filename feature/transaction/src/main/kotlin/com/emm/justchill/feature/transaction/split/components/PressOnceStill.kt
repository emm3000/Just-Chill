package com.emm.justchill.feature.transaction.split.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlinx.coroutines.delay

@Composable
internal fun rememberPressOnceStill(whatMoves: Any): (() -> Unit) -> Unit {
    val doubleTapMillis: Long = LocalViewConfiguration.current.doubleTapTimeoutMillis
    var settled: Any by remember { mutableStateOf(whatMoves) }

    LaunchedEffect(whatMoves) {
        delay(doubleTapMillis)
        settled = whatMoves
    }
    return { onPress: () -> Unit -> if (settled == whatMoves) onPress() }
}

package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter

@Composable
fun TabReselectedEffect(tab: BottomBarRoute, reselections: Flow<BottomBarRoute>, onReselect: suspend () -> Unit) {
    val currentOnReselect: suspend () -> Unit by rememberUpdatedState(onReselect)

    LaunchedEffect(tab, reselections) {
        reselections
            .filter { reselected -> reselected == tab }
            .collectLatest { currentOnReselect() }
    }
}

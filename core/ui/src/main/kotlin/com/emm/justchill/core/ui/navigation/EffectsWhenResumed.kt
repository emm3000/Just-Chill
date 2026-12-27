package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.emm.justchill.core.presentation.mvi.UiEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun <E : UiEffect> EffectsWhenResumed(effects: Flow<E>, onEffect: suspend (E) -> Unit) {
    val lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
    val currentOnEffect: suspend (E) -> Unit by rememberUpdatedState(onEffect)

    LaunchedEffect(effects, lifecycleOwner) {
        val screenScope: CoroutineScope = this
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            effects.collect { effect ->
                screenScope.launch(start = CoroutineStart.UNDISPATCHED) { currentOnEffect(effect) }
            }
        }
    }
}

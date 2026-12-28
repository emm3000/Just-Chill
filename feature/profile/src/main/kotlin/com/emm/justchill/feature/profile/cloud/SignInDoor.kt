package com.emm.justchill.feature.profile.cloud

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
internal fun rememberSignInDoor(onOpen: () -> Unit, onReturn: () -> Unit): () -> Unit {
    val isAway: MutableState<Boolean> = rememberSaveable { mutableStateOf(false) }
    val currentOnReturn: () -> Unit by rememberUpdatedState(onReturn)

    LifecycleResumeEffect(Unit) {
        if (isAway.value) {
            isAway.value = false
            currentOnReturn()
        }
        onPauseOrDispose {}
    }

    return {
        isAway.value = true
        onOpen()
    }
}

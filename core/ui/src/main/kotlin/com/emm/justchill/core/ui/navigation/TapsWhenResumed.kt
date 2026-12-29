package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emm.justchill.core.presentation.mvi.UiIntent

@Composable
fun <I : UiIntent> rememberTapsWhenResumed(onTap: (I) -> Unit): (I) -> Unit {
    val lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
    val currentOnTap: (I) -> Unit by rememberUpdatedState(onTap)
    val sheets: SheetsOfThePage? = LocalSheetsOfThePage.current

    return remember(lifecycleOwner, sheets) {
        { tap: I ->
            val isResumed: Boolean = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if (isResumed && sheets?.isCovered() != true) currentOnTap(tap)
        }
    }
}

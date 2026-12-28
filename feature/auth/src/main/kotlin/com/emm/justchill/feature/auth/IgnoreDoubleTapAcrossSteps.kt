package com.emm.justchill.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.reflect.KClass

@Composable
internal fun Modifier.ignoreDoubleTapAcrossSteps(step: KClass<out AuthUiState>): Modifier {
    val currentStep: KClass<out AuthUiState> by rememberUpdatedState(step)

    return pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val firstTap: PointerInputChange = awaitChange { it.changedToUp() }
                val tappedStep: KClass<out AuthUiState> = currentStep
                val nextTap: PointerInputChange = awaitChange { it.changedToDown() }
                val isDoubleTap: Boolean =
                    nextTap.uptimeMillis - firstTap.uptimeMillis <= viewConfiguration.doubleTapTimeoutMillis
                if (isDoubleTap && currentStep != tappedStep) nextTap.consume()
            }
        }
    }
}

private suspend fun AwaitPointerEventScope.awaitChange(
    isAwaited: (PointerInputChange) -> Boolean,
): PointerInputChange {
    while (true) {
        val event: PointerEvent = awaitPointerEvent(PointerEventPass.Initial)
        val change: PointerInputChange? = event.changes.firstOrNull(isAwaited)
        if (change != null) return change
    }
}

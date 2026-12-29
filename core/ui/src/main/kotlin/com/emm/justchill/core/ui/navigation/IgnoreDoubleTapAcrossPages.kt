package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput

private class LiftedFinger(val position: Offset, val uptimeMillis: Long, val page: Any?)

@Composable
fun Modifier.ignoreDoubleTapAcrossPages(currentPage: () -> Any?): Modifier {
    val page: () -> Any? by rememberUpdatedState(currentPage)

    return pointerInput(Unit) {
        awaitPointerEventScope {
            var lifted: LiftedFinger? = null
            var secondDown: PointerInputChange? = null
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { change: PointerInputChange ->
                    if (change.changedToDown() && repeatsOnAnotherPage(lifted, change, page())) secondDown = change
                    if (change.changedToUp()) {
                        lifted = LiftedFinger(change.position, change.uptimeMillis, page())
                        if (isTap(secondDown, change)) change.consume()
                    }
                }
            }
        }
    }
}

private fun AwaitPointerEventScope.repeatsOnAnotherPage(
    lifted: LiftedFinger?,
    down: PointerInputChange,
    page: Any?,
): Boolean {
    if (lifted == null || lifted.page == page) return false
    val touchTarget: Size = viewConfiguration.minimumTouchTargetSize.toSize()
    val samePlace: Rect = Rect(lifted.position - touchTarget.center, touchTarget)
    val isInTime: Boolean = down.uptimeMillis - lifted.uptimeMillis <= viewConfiguration.doubleTapTimeoutMillis
    return isInTime && down.position in samePlace
}

private fun AwaitPointerEventScope.isTap(down: PointerInputChange?, up: PointerInputChange): Boolean = down != null &&
    down.id == up.id &&
    up.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis &&
    (up.position - down.position).getDistance() <= viewConfiguration.touchSlop

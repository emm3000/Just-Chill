package com.emm.justchill.core.ui.navigation

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalView

@Composable
fun Modifier.ignoreDoubleTapAcrossPages(currentPage: () -> Any?): Modifier {
    val page: () -> Any? by rememberUpdatedState(currentPage)
    val view: View = LocalView.current
    var root: LayoutCoordinates? by remember { mutableStateOf(null) }

    return onPlaced { coordinates: LayoutCoordinates -> root = coordinates }.pointerInput(view) {
        awaitPointerEventScope {
            var liftedHere: LiftedFinger? = null
            var secondDown: PointerInputChange? = null
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { change: PointerInputChange ->
                    val onScreen: Offset = root?.localToScreen(change.position) ?: change.position
                    val lifted: LiftedFinger? = latestOf(liftedHere, view.lastLiftOnASheet)
                    if (change.changedToDown() && repeatsOnAnotherPage(lifted, change, onScreen, page())) {
                        secondDown = change
                    }
                    if (change.changedToUp()) {
                        liftedHere = LiftedFinger(onScreen, change.uptimeMillis, page())
                        if (isTap(secondDown, change)) change.consume()
                    }
                }
            }
        }
    }
}

private fun latestOf(here: LiftedFinger?, onASheet: LiftedFinger?): LiftedFinger? =
    listOfNotNull(here, onASheet).maxByOrNull(LiftedFinger::uptimeMillis)

private fun AwaitPointerEventScope.repeatsOnAnotherPage(
    lifted: LiftedFinger?,
    down: PointerInputChange,
    downOnScreen: Offset,
    page: Any?,
): Boolean {
    if (lifted == null || lifted.page == page) return false
    val touchTarget: Size = viewConfiguration.minimumTouchTargetSize.toSize()
    val samePlace: Rect = Rect(lifted.positionOnScreen - touchTarget.center, touchTarget)
    val isInTime: Boolean = down.uptimeMillis - lifted.uptimeMillis <= viewConfiguration.doubleTapTimeoutMillis
    return isInTime && downOnScreen in samePlace
}

private fun AwaitPointerEventScope.isTap(down: PointerInputChange?, up: PointerInputChange): Boolean = down != null &&
    down.id == up.id &&
    up.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis &&
    (up.position - down.position).getDistance() <= viewConfiguration.touchSlop

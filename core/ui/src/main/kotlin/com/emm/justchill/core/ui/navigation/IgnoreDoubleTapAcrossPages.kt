package com.emm.justchill.core.ui.navigation

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
            val secondTap = SecondTap(viewConfiguration, density = this)
            var liftedHere: LiftedFinger? = null
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { change: PointerInputChange ->
                    val finger: Finger = change.fingerOn(checkNotNull(root))
                    if (change.changedToDown()) {
                        secondTap.onDown(finger, latestOf(liftedHere, view.lastLiftOnASheet), page())
                    }
                    if (change.changedToUp()) {
                        liftedHere = LiftedFinger(finger, page())
                        view.lastLiftOnAPage = liftedHere
                        if (secondTap.endsWith(finger)) change.consume()
                    }
                }
            }
        }
    }
}

private fun PointerInputChange.fingerOn(root: LayoutCoordinates): Finger =
    Finger(id.value, root.localToScreen(position), uptimeMillis)

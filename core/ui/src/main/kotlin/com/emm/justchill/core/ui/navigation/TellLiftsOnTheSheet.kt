package com.emm.justchill.core.ui.navigation

import android.view.KeyboardShortcutGroup
import android.view.Menu
import android.view.MotionEvent
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

@Composable
internal fun TellLiftsOnTheSheet(pageUnder: View) {
    val window: Window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return

    DisposableEffect(window, pageUnder) {
        val untold: Window.Callback = window.callback
        window.callback = LiftTeller(untold) { position: Offset, uptimeMillis: Long ->
            pageUnder.lastLiftOnASheet = LiftedFinger(position, uptimeMillis, page = window)
        }
        onDispose { window.callback = untold }
    }
}

private class LiftTeller(
    private val untold: Window.Callback,
    private val onLift: (positionOnScreen: Offset, uptimeMillis: Long) -> Unit,
) : Window.Callback by untold {

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val isLift: Boolean =
            event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_POINTER_UP
        if (isLift) onLift(event.liftedPositionOnScreen(), event.eventTime)
        return untold.dispatchTouchEvent(event)
    }

    override fun onProvideKeyboardShortcuts(data: MutableList<KeyboardShortcutGroup>?, menu: Menu?, deviceId: Int) =
        untold.onProvideKeyboardShortcuts(data, menu, deviceId)
}

private fun MotionEvent.liftedPositionOnScreen(): Offset {
    val windowOrigin = Offset(x = rawX - x, y = rawY - y)
    return windowOrigin + Offset(x = getX(actionIndex), y = getY(actionIndex))
}

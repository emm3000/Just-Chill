package com.emm.justchill.core.ui.navigation

import android.view.MotionEvent
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.window.DialogWindowProvider

@Composable
internal fun IgnoreDoubleTapAcrossSheets(pageUnder: View) {
    val window: Window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    val limits: ViewConfiguration = LocalViewConfiguration.current
    val density: Density = LocalDensity.current

    DisposableEffect(window, pageUnder, limits, density) {
        val unguarded: Window.Callback = window.callback
        window.callback = SheetGuard(unguarded, pageUnder, SecondTap(limits, density))
        onDispose { window.callback = unguarded }
    }
}

private class SheetGuard(
    private val unguarded: Window.Callback,
    private val pageUnder: View,
    private val secondTap: SecondTap,
) : Window.Callback by unguarded {

    private val thisSheet: Any = Any()

    override fun dispatchTouchEvent(event: MotionEvent): Boolean = when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
            secondTap.onDown(event.finger(), pageUnder.lastLift, thisSheet)
            unguarded.dispatchTouchEvent(event)
        }

        MotionEvent.ACTION_POINTER_UP -> {
            pageUnder.lastLiftOnASheet = LiftedFinger(event.finger(), thisSheet)
            unguarded.dispatchTouchEvent(event)
        }

        MotionEvent.ACTION_UP -> {
            val finger: Finger = event.finger()
            pageUnder.lastLiftOnASheet = LiftedFinger(finger, thisSheet)
            if (secondTap.endsWith(finger)) cancelThePress(event) else unguarded.dispatchTouchEvent(event)
        }

        else -> unguarded.dispatchTouchEvent(event)
    }

    private fun cancelThePress(lift: MotionEvent): Boolean {
        val cancel: MotionEvent = MotionEvent.obtain(lift)
        cancel.action = MotionEvent.ACTION_CANCEL
        return unguarded.dispatchTouchEvent(cancel).also { cancel.recycle() }
    }
}

private fun MotionEvent.finger(): Finger {
    val windowOrigin: Offset = Offset(x = rawX - x, y = rawY - y)
    val position: Offset = Offset(x = getX(actionIndex), y = getY(actionIndex))
    return Finger(getPointerId(actionIndex).toLong(), windowOrigin + position, eventTime)
}

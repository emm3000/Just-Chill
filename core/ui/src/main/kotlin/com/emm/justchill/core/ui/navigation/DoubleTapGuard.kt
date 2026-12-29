package com.emm.justchill.core.ui.navigation

import android.view.MotionEvent
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.window.DialogWindowProvider
import com.emm.justchill.core.ui.R

// The first tap of a double tap can close a sheet, and the second then presses the page under it: on
// "Transferencia" that stored a payment nobody asked for (#1071). So a second tap is ignored when it comes
// at once and in the same place, but on another page or sheet than the first.
private class DoubleTap(private val limits: ViewConfiguration, density: Density) {

    private val touchTarget: Size = with(density) { limits.minimumTouchTargetSize.toSize() }
    private var secondDown: Touch? = null

    fun onDown(down: Touch, lastTouch: LastTouch?, pageOrSheet: Any?) {
        if (repeatsTheLastTouch(down, lastTouch, pageOrSheet)) {
            secondDown = down
        } else if (secondDown?.pointerId == down.pointerId) {
            secondDown = null
        }
    }

    fun isSecondTap(up: Touch): Boolean {
        val down: Touch = secondDown ?: return false
        return down.pointerId == up.pointerId &&
            up.uptimeMillis - down.uptimeMillis < limits.longPressTimeoutMillis &&
            (up.positionOnScreen - down.positionOnScreen).getDistance() <= limits.touchSlop
    }

    private fun repeatsTheLastTouch(down: Touch, lastTouch: LastTouch?, pageOrSheet: Any?): Boolean {
        if (lastTouch == null || lastTouch.pageOrSheet == pageOrSheet) return false
        val firstUp: Touch = lastTouch.up
        val samePlace: Rect = Rect(firstUp.positionOnScreen - touchTarget.center, touchTarget)
        val isInTime: Boolean = down.uptimeMillis - firstUp.uptimeMillis <= limits.doubleTapTimeoutMillis
        return isInTime && down.positionOnScreen in samePlace
    }
}

private class Touch(val pointerId: Long, val positionOnScreen: Offset, val uptimeMillis: Long)

private class LastTouch(val up: Touch, val pageOrSheet: Any?)

// A page and a sheet are two windows, and neither hears the touches of the other. The View of the page is
// the one thing that both can reach, so each leaves its last touch there.
private var View.lastTouchOnAPage: LastTouch?
    get() = getTag(R.id.last_touch_on_a_page) as? LastTouch
    set(value) = setTag(R.id.last_touch_on_a_page, value)

private var View.lastTouchOnASheet: LastTouch?
    get() = getTag(R.id.last_touch_on_a_sheet) as? LastTouch
    set(value) = setTag(R.id.last_touch_on_a_sheet, value)

private fun latestOf(one: LastTouch?, other: LastTouch?): LastTouch? =
    listOfNotNull(one, other).maxByOrNull { touch: LastTouch -> touch.up.uptimeMillis }

@Composable
fun Modifier.ignoreDoubleTapAcrossPages(currentPage: () -> Any?): Modifier {
    val page: () -> Any? by rememberUpdatedState(currentPage)
    val view: View = LocalView.current
    var root: LayoutCoordinates? by remember { mutableStateOf(null) }

    return onPlaced { coordinates: LayoutCoordinates -> root = coordinates }.pointerInput(view) {
        awaitPointerEventScope {
            val doubleTap = DoubleTap(viewConfiguration, density = this)
            // Not read from the View: a guard inside another one, as in the sign-in, writes its own page there.
            var lastTouchHere: LastTouch? = null
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { change: PointerInputChange ->
                    val touch: Touch = change.touchIn(checkNotNull(root))
                    if (change.changedToDown()) {
                        doubleTap.onDown(touch, latestOf(lastTouchHere, view.lastTouchOnASheet), page())
                    }
                    if (change.changedToUp()) {
                        lastTouchHere = LastTouch(touch, page())
                        view.lastTouchOnAPage = lastTouchHere
                        // Only the end of the tap is taken, so a swipe or a long press that starts at once still works.
                        if (doubleTap.isSecondTap(touch)) change.consume()
                    }
                }
            }
        }
    }
}

private fun PointerInputChange.touchIn(root: LayoutCoordinates): Touch =
    Touch(id.value, root.localToScreen(position), uptimeMillis)

// It listens to the window of the sheet and not to its content, because a tap on the dark area around the
// sheet closes it too, and that area is outside the content.
@Composable
internal fun IgnoreDoubleTapAcrossSheets(pageUnder: View) {
    val window: Window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    val limits: ViewConfiguration = LocalViewConfiguration.current
    val density: Density = LocalDensity.current

    DisposableEffect(window, pageUnder, limits, density) {
        val unguarded: Window.Callback = window.callback
        window.callback = SheetDoubleTapGuard(unguarded, pageUnder, DoubleTap(limits, density))
        onDispose { window.callback = unguarded }
    }
}

private class SheetDoubleTapGuard(
    private val unguarded: Window.Callback,
    private val pageUnder: View,
    private val doubleTap: DoubleTap,
) : Window.Callback by unguarded {

    private val thisSheet: Any = Any()

    override fun dispatchTouchEvent(event: MotionEvent): Boolean = when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
            val lastTouch: LastTouch? = latestOf(pageUnder.lastTouchOnAPage, pageUnder.lastTouchOnASheet)
            doubleTap.onDown(event.touch(), lastTouch, thisSheet)
            unguarded.dispatchTouchEvent(event)
        }

        // Another finger is still down, and a cancel would end its touch too, so this one is never ignored.
        MotionEvent.ACTION_POINTER_UP -> {
            pageUnder.lastTouchOnASheet = LastTouch(event.touch(), thisSheet)
            unguarded.dispatchTouchEvent(event)
        }

        MotionEvent.ACTION_UP -> {
            val touch: Touch = event.touch()
            pageUnder.lastTouchOnASheet = LastTouch(touch, thisSheet)
            if (doubleTap.isSecondTap(touch)) cancelThePress(event) else unguarded.dispatchTouchEvent(event)
        }

        else -> unguarded.dispatchTouchEvent(event)
    }

    // The sheet already heard the finger go down: with no end at all, the option would stay pressed.
    private fun cancelThePress(up: MotionEvent): Boolean {
        val cancel: MotionEvent = MotionEvent.obtain(up)
        cancel.action = MotionEvent.ACTION_CANCEL
        return unguarded.dispatchTouchEvent(cancel).also { cancel.recycle() }
    }
}

private fun MotionEvent.touch(): Touch {
    val windowOrigin: Offset = Offset(x = rawX - x, y = rawY - y)
    val position: Offset = Offset(x = getX(actionIndex), y = getY(actionIndex))
    return Touch(getPointerId(actionIndex).toLong(), windowOrigin + position, eventTime)
}

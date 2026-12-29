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

private class SecondTapDetector(private val limits: ViewConfiguration, density: Density) {

    private val touchTarget: Size = with(density) { limits.minimumTouchTargetSize.toSize() }
    private var secondDown: Touch? = null

    fun onDown(down: Touch, lastTouch: LastTouch?, pageOrSheet: Any?) {
        val isOnAnotherPageOrSheet: Boolean = lastTouch != null && lastTouch.pageOrSheet != pageOrSheet
        if (isOnAnotherPageOrSheet && isAtOnceAndInPlace(down, lastTouch.up)) {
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

    private fun isAtOnceAndInPlace(down: Touch, firstUp: Touch): Boolean {
        val place: Rect = Rect(firstUp.positionOnScreen - touchTarget.center, touchTarget)
        val isAtOnce: Boolean = down.uptimeMillis - firstUp.uptimeMillis <= limits.doubleTapTimeoutMillis
        return isAtOnce && down.positionOnScreen in place
    }
}

private class Touch(val pointerId: Long, val positionOnScreen: Offset, val uptimeMillis: Long)

private class LastTouch(val up: Touch, val pageOrSheet: Any?)

private var View.sharedLastTouchOnAPage: LastTouch?
    get() = getTag(R.id.last_touch_on_a_page) as? LastTouch
    set(value) = setTag(R.id.last_touch_on_a_page, value)

private var View.sharedLastTouchOnASheet: LastTouch?
    get() = getTag(R.id.last_touch_on_a_sheet) as? LastTouch
    set(value) = setTag(R.id.last_touch_on_a_sheet, value)

private fun laterOf(one: LastTouch?, other: LastTouch?): LastTouch? =
    listOfNotNull(one, other).maxByOrNull { touch: LastTouch -> touch.up.uptimeMillis }

@Composable
fun Modifier.ignoreDoubleTapAcrossPages(currentPage: () -> Any?): Modifier {
    val page: () -> Any? by rememberUpdatedState(currentPage)
    val view: View = LocalView.current
    var root: LayoutCoordinates? by remember { mutableStateOf(null) }

    return onPlaced { coordinates: LayoutCoordinates -> root = coordinates }.pointerInput(view) {
        awaitPointerEventScope {
            val detector = SecondTapDetector(viewConfiguration, density = this)
            var ownLastTouch: LastTouch? = null
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { change: PointerInputChange ->
                    val touch: Touch = change.touchIn(checkNotNull(root))
                    if (change.changedToDown()) {
                        detector.onDown(touch, laterOf(ownLastTouch, view.sharedLastTouchOnASheet), page())
                    }
                    if (change.changedToUp()) {
                        ownLastTouch = LastTouch(touch, page())
                        view.sharedLastTouchOnAPage = ownLastTouch
                        if (detector.isSecondTap(touch)) change.consume()
                    }
                }
            }
        }
    }
}

private fun PointerInputChange.touchIn(root: LayoutCoordinates): Touch =
    Touch(id.value, root.localToScreen(position), uptimeMillis)

@Composable
internal fun IgnoreDoubleTapAcrossSheets(pageUnder: View) {
    val window: Window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    val limits: ViewConfiguration = LocalViewConfiguration.current
    val density: Density = LocalDensity.current

    DisposableEffect(window, pageUnder, limits, density) {
        val unguarded: Window.Callback = window.callback
        window.callback = SheetDoubleTapGuard(unguarded, pageUnder, SecondTapDetector(limits, density))
        onDispose { window.callback = unguarded }
    }
}

private class SheetDoubleTapGuard(
    private val unguarded: Window.Callback,
    private val pageUnder: View,
    private val detector: SecondTapDetector,
) : Window.Callback by unguarded {

    private val thisSheet: Any = Any()

    override fun dispatchTouchEvent(event: MotionEvent): Boolean = when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
            val lastTouch: LastTouch? = laterOf(pageUnder.sharedLastTouchOnAPage, pageUnder.sharedLastTouchOnASheet)
            detector.onDown(event.touch(), lastTouch, thisSheet)
            unguarded.dispatchTouchEvent(event)
        }

        MotionEvent.ACTION_POINTER_UP -> {
            pageUnder.sharedLastTouchOnASheet = LastTouch(event.touch(), thisSheet)
            unguarded.dispatchTouchEvent(event)
        }

        MotionEvent.ACTION_UP -> {
            val touch: Touch = event.touch()
            pageUnder.sharedLastTouchOnASheet = LastTouch(touch, thisSheet)
            if (detector.isSecondTap(touch)) releaseWithoutAClick(event) else unguarded.dispatchTouchEvent(event)
        }

        else -> unguarded.dispatchTouchEvent(event)
    }

    private fun releaseWithoutAClick(up: MotionEvent): Boolean {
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

package com.emm.justchill.shell

import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onLast

private const val MIDDLE: Float = 0.5f
private const val LONGER_THAN_A_DOUBLE_TAP_MILLIS: Long = 600L

internal fun ComposeTestRule.tapTheSameSpot(
    target: SemanticsMatcher,
    taps: Int,
    gapMillis: Long,
    downTheTarget: Float = MIDDLE,
) {
    tapAgainAt(spotOn(target, downTheTarget), taps, gapMillis)
}

internal fun ComposeTestRule.tapAgainAt(spot: Offset, taps: Int, gapMillis: Long) {
    mainClock.autoAdvance = false
    tapTheWindowOnTop(spot)
    repeat(taps - 1) {
        letTheHostWorkFor(gapMillis)
        tapTheWindowOnTop(spot)
    }
    mainClock.autoAdvance = true
    waitForIdle()
}

internal fun ComposeTestRule.tapThroughTheWindow(target: SemanticsMatcher) {
    waitUntilStill(target)
    val spot: Offset = spotOn(target)
    mainClock.advanceTimeBy(LONGER_THAN_A_DOUBLE_TAP_MILLIS)
    tapTheWindowOnTop(spot)
    waitForIdle()
}

internal fun ComposeTestRule.spotOn(target: SemanticsMatcher, downTheTarget: Float = MIDDLE): Offset {
    waitForIdle()
    val node: SemanticsNode = onNode(target).fetchSemanticsNode()
    return node.positionOnScreen + Offset(x = node.size.width * MIDDLE, y = node.size.height * downTheTarget)
}

internal fun ComposeTestRule.tapTheWindowOnTop(spot: Offset) {
    val root: RootForTest? = onAllNodes(isRoot()).onLast().fetchSemanticsNode().root
    val window: View = checkNotNull(root as? ViewRootForTest).view.rootView
    runOnUiThread {
        window.touch(MotionEvent.ACTION_DOWN, spot, mainClock.currentTime)
        window.touch(MotionEvent.ACTION_UP, spot, mainClock.currentTime)
    }
}

private fun View.touch(action: Int, spot: Offset, uptimeMillis: Long) {
    val origin: IntArray = IntArray(2).also(::getLocationOnScreen)
    val event: MotionEvent = MotionEvent.obtain(uptimeMillis, uptimeMillis, action, spot.x, spot.y, 0)
    event.source = InputDevice.SOURCE_TOUCHSCREEN
    event.offsetLocation(-origin[0].toFloat(), -origin[1].toFloat())
    dispatchTouchEvent(event)
    event.recycle()
}

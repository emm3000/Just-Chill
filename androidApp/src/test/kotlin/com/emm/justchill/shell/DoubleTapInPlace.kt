package com.emm.justchill.shell

import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import org.robolectric.Shadows.shadowOf

internal val DOUBLE_TAP_GAPS_MILLIS: List<Long> = listOf(16L, 50L, 100L, 180L, 300L)

private const val FRAME_MILLIS: Long = 16L

internal fun ComposeTestRule.doubleTapInPlace(target: SemanticsMatcher, gapMillis: Long) {
    tapTwice(target, gapMillis, TapPlace.Middle, TapPlace.Middle)
}

internal fun ComposeTestRule.tapBothEnds(target: SemanticsMatcher, gapMillis: Long) {
    tapTwice(target, gapMillis, TapPlace.Start, TapPlace.End)
}

private fun ComposeTestRule.tapTwice(target: SemanticsMatcher, gapMillis: Long, first: TapPlace, second: TapPlace) {
    waitForIdle()
    val bounds: Rect = onNode(target).fetchSemanticsNode().boundsInRoot
    mainClock.autoAdvance = false
    onRoot().performTouchInput { click(first.within(bounds)) }
    letTheHostWorkFor(gapMillis)
    onRoot().performTouchInput { click(second.within(bounds)) }
    mainClock.autoAdvance = true
    waitForIdle()
}

private fun TapPlace.within(bounds: Rect): Offset =
    Offset(x = bounds.left + bounds.width * acrossTheTarget, y = bounds.center.y)

internal fun ComposeTestRule.letTheHostWorkFor(millis: Long) {
    var left: Long = millis
    while (left > 0L) {
        val step: Long = minOf(FRAME_MILLIS, left)
        shadowOf(Looper.getMainLooper()).idle()
        mainClock.advanceTimeBy(step, ignoreFrameDuration = true)
        left -= step
    }
    shadowOf(Looper.getMainLooper()).idle()
}

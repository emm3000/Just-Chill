package com.emm.justchill.shell

import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import org.robolectric.Shadows.shadowOf

internal val DOUBLE_TAP_GAPS_MILLIS: List<Long> = listOf(16L, 50L, 100L, 180L, 300L)

private const val FRAME_MILLIS: Long = 16L

internal fun ComposeTestRule.doubleTapInPlace(target: SemanticsMatcher, gapMillis: Long) {
    waitForIdle()
    val place: Offset = onNode(target).fetchSemanticsNode().boundsInRoot.center
    mainClock.autoAdvance = false
    onNode(target).performClick()
    letTheHostWorkFor(gapMillis)
    onRoot().performTouchInput { click(place) }
    mainClock.autoAdvance = true
    waitForIdle()
}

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

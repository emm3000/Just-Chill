package com.emm.justchill.shell

import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performTouchInput
import org.robolectric.Shadows.shadowOf

private const val FRAME_MILLIS: Long = 16L
private const val MIDDLE: Float = 0.5f

internal fun ComposeTestRule.tapTheSameSpot(
    target: SemanticsMatcher,
    taps: Int,
    gapMillis: Long,
    downTheTarget: Float = MIDDLE,
) {
    waitForIdle()
    val spot: Offset = onNode(target).fetchSemanticsNode().spotOnScreen(downTheTarget)
    mainClock.autoAdvance = false
    tapTheWindowOnTop(spot)
    repeat(taps - 1) {
        letFramesPass(gapMillis)
        tapTheWindowOnTop(spot)
    }
    mainClock.autoAdvance = true
    waitForIdle()
}

private fun ComposeTestRule.tapTheWindowOnTop(spot: Offset) {
    val window: SemanticsNode = onAllNodes(isRoot()).onLast().fetchSemanticsNode()
    onAllNodes(isRoot()).onLast().performTouchInput { click(spot - window.positionOnScreen) }
}

private fun ComposeTestRule.letFramesPass(millis: Long) {
    var left: Long = millis
    while (left > 0L) {
        val step: Long = minOf(FRAME_MILLIS, left)
        shadowOf(Looper.getMainLooper()).idle()
        mainClock.advanceTimeBy(step, ignoreFrameDuration = true)
        left -= step
    }
    shadowOf(Looper.getMainLooper()).idle()
}

private fun SemanticsNode.spotOnScreen(downTheNode: Float): Offset =
    positionOnScreen + Offset(x = size.width * MIDDLE, y = size.height * downTheNode)

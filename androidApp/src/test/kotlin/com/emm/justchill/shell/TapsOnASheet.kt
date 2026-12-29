package com.emm.justchill.shell

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performTouchInput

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
        letTheHostWorkFor(gapMillis)
        tapTheWindowOnTop(spot)
    }
    mainClock.autoAdvance = true
    waitForIdle()
}

private fun ComposeTestRule.tapTheWindowOnTop(spot: Offset) {
    val window: SemanticsNode = onAllNodes(isRoot()).onLast().fetchSemanticsNode()
    onAllNodes(isRoot()).onLast().performTouchInput { click(spot - window.positionOnScreen) }
}

private fun SemanticsNode.spotOnScreen(downTheNode: Float): Offset =
    positionOnScreen + Offset(x = size.width * MIDDLE, y = size.height * downTheNode)

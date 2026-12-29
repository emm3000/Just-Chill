package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput

internal class TwoControls(val first: SemanticsMatcher, val second: SemanticsMatcher)

internal fun control(label: String): SemanticsMatcher = hasText(label, substring = true) and hasClickAction()

internal fun ComposeTestRule.assertNoSheetIsOpenAfterBack(
    controls: TwoControls,
    gapMillis: Long,
    wayBack: String = "Volver",
) {
    waitUntilStill(controls.first)
    waitUntilStill(controls.second)

    tapThePageTwice(controls, gapMillis)
    waitUntilGone(controls.first, from = hasContentDescription(wayBack))
    waitForIdle()
    onNode(hasContentDescription(wayBack)).performClick()

    assertNoSheetIsOpenOver(controls.first)
}

internal fun ComposeTestRule.assertNoSheetIsOpenOver(page: SemanticsMatcher) {
    waitUntilStill(page)
    onAllNodes(isRoot()).assertCountEquals(1)
}

internal fun ComposeTestRule.tapThePageTwice(controls: TwoControls, gapMillis: Long) {
    mainClock.autoAdvance = false
    onNode(controls.first).performTouchInput { click() }
    letTheHostWorkFor(gapMillis)
    onNode(controls.second).performTouchInput { click() }
    mainClock.autoAdvance = true
    waitForIdle()
}

internal fun ComposeTestRule.waitUntilStill(node: SemanticsMatcher) {
    waitUntilDrawn(node)
    waitForIdle()
}

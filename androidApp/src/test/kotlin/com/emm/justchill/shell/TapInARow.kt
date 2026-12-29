package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick

private const val WAY_BACK: String = "Volver"

internal fun ComposeTestRule.assertOneBackReturnsTo(
    target: SemanticsMatcher,
    ledgerIo: HoldableIo,
    wayBack: String = WAY_BACK,
) {
    listOf(16L, DOUBLE_TAP_GAP_MILLIS, 180L).forEach { gapMillis: Long ->
        waitUntilDrawn(target)
        tapInARow(target, target, ledgerIo, wayBack, gapMillis)

        goBackTo(target, wayBack)
    }
}

internal fun ComposeTestRule.tapInARow(
    first: SemanticsMatcher,
    second: SemanticsMatcher,
    ledgerIo: HoldableIo,
    wayBack: String = WAY_BACK,
    gapMillis: Long = DOUBLE_TAP_GAP_MILLIS,
) {
    waitForIdle()
    ledgerIo.hold()
    mainClock.autoAdvance = false
    onNode(first).performClick()
    mainClock.advanceTimeBy(gapMillis)
    onNode(second).performClick()
    mainClock.autoAdvance = true
    ledgerIo.release()
    waitUntilGone(first, from = hasContentDescription(wayBack))
    waitForIdle()
}

internal fun ComposeTestRule.goBackTo(page: SemanticsMatcher, wayBack: String = WAY_BACK) {
    onNode(hasContentDescription(wayBack)).performClick()
    waitUntilDrawn(page)
    waitForIdle()
    onNode(page).assertIsDisplayed()
}

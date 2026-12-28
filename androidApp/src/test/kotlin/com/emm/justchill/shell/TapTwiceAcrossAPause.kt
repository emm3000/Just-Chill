package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick

internal const val DOUBLE_TAP_GAP_MILLIS: Long = 100L

internal fun ComposeTestRule.tapTwiceAcrossAPause(phone: PausableHost, target: SemanticsMatcher) {
    onNode(target).performClick()
    waitForIdle()
    runOnUiThread(phone::pause)
    mainClock.advanceTimeBy(DOUBLE_TAP_GAP_MILLIS)
    onNode(target).performClick()
    waitForIdle()
    runOnUiThread(phone::resume)
    waitForIdle()
}

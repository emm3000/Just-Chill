package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.percentOffset
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput

private const val WAY_BACK: String = "Volver"
private const val BEFORE_THE_NEW_PAGE_COVERS_THE_ROW_MILLIS: Long = 16L

internal enum class TapPlace(val acrossTheTarget: Float) { Start(0.1f), Middle(0.5f), End(0.9f) }

private val sameSpot: Pair<TapPlace, TapPlace> = TapPlace.Middle to TapPlace.Middle
private val bothEnds: Pair<TapPlace, TapPlace> = TapPlace.Start to TapPlace.End

internal fun ComposeTestRule.assertOneBackReturnsTo(
    target: SemanticsMatcher,
    ledgerIo: HoldableIo,
    wayBack: String = WAY_BACK,
) {
    listOf(sameSpot, bothEnds).forEach { places: Pair<TapPlace, TapPlace> ->
        listOf(16L, DOUBLE_TAP_GAP_MILLIS, 180L).forEach { gapMillis: Long ->
            waitUntilDrawn(target)
            tapInARow(target, target, ledgerIo, wayBack, gapMillis, places)

            goBackTo(target, wayBack)
        }
    }
}

internal fun ComposeTestRule.assertNoSheetIsLeftOpen(
    openingPage: SemanticsMatcher,
    openingSheet: SemanticsMatcher,
    ledgerIo: HoldableIo,
) {
    tapInARow(openingPage, openingSheet, ledgerIo, gapMillis = BEFORE_THE_NEW_PAGE_COVERS_THE_ROW_MILLIS)

    goBackTo(openingPage)

    onAllNodes(isRoot()).assertCountEquals(1)
}

internal fun ComposeTestRule.tapInARow(
    first: SemanticsMatcher,
    second: SemanticsMatcher,
    ledgerIo: HoldableIo,
    wayBack: String = WAY_BACK,
    gapMillis: Long = DOUBLE_TAP_GAP_MILLIS,
    places: Pair<TapPlace, TapPlace> = sameSpot,
) {
    waitForIdle()
    ledgerIo.hold()
    mainClock.autoAdvance = false
    tapAt(first, places.first)
    mainClock.advanceTimeBy(gapMillis)
    tapAt(second, places.second)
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

private fun ComposeTestRule.tapAt(target: SemanticsMatcher, place: TapPlace) {
    onNode(target).performTouchInput { click(percentOffset(place.acrossTheTarget, 0.5f)) }
}

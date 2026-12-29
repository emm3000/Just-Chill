package com.emm.justchill.core.ui.navigation

import android.view.View
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

internal val LocalSheetsOfThePage: ProvidableCompositionLocal<SheetsOfThePage?> = staticCompositionLocalOf { null }

internal class SheetsOfThePage(val isCovered: () -> Boolean) {

    private val openSheets: MutableList<OpenSheet> = mutableListOf()
    private var hasBeenOnTop: Boolean = false

    fun add(sheet: OpenSheet) {
        openSheets += sheet
    }

    fun remove(sheet: OpenSheet) {
        openSheets -= sheet
    }

    fun onPageOnTop() {
        hasBeenOnTop = true
    }

    fun onPageCovered() {
        if (!hasBeenOnTop) return
        openSheets.filter(OpenSheet::isLastTapOnThePageUnder).forEach { sheet: OpenSheet -> sheet.onClose() }
    }
}

internal class OpenSheet(private val pageUnder: View, val onClose: () -> Unit) {

    val isLastTapOnThePageUnder: Boolean
        get() {
            val lastLift: LiftedFinger = pageUnder.lastLift ?: return false
            return lastLift === pageUnder.lastLiftOnAPage
        }
}

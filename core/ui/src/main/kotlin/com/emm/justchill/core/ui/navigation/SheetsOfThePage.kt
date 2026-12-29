package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

internal val LocalSheetsOfThePage: ProvidableCompositionLocal<SheetsOfThePage?> = staticCompositionLocalOf { null }

internal class SheetsOfThePage(val isCovered: () -> Boolean) {

    private val closings: MutableList<() -> Unit> = mutableListOf()
    private var shortcutsWhileOnTop: Int? = null
    private var hasASheetOpenedThePage: Boolean = false

    val areUnderAPageTheyOpened: Boolean
        get() = hasASheetOpenedThePage && isCovered()

    fun add(close: () -> Unit) {
        closings += close
    }

    fun remove(close: () -> Unit) {
        closings -= close
    }

    fun onPageOpenedByASheet() {
        hasASheetOpenedThePage = true
    }

    fun onPageOnTop(shortcuts: Int) {
        shortcutsWhileOnTop = shortcuts
        hasASheetOpenedThePage = false
    }

    fun onPageCovered(shortcuts: Int) {
        if (hasASheetOpenedThePage || shortcuts != shortcutsWhileOnTop) return
        closings.toList().forEach { close: () -> Unit -> close() }
    }
}

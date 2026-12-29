package com.emm.justchill.core.ui.navigation

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView

internal val LocalSheetsOfThePage: ProvidableCompositionLocal<SheetsOfThePage?> = staticCompositionLocalOf { null }

internal class SheetsOfThePage(val isCovered: () -> Boolean) {

    private val openSheets: MutableList<OpenSheet> = mutableListOf()
    private var hasBeenOnTop: Boolean = false

    fun open(pageUnder: View, onClose: () -> Unit): OpenSheet {
        val sheet = OpenSheet(pageUnder, isOpenedAsThePageLeaves = hasBeenOnTop && isCovered(), onClose = onClose)
        openSheets += sheet
        return sheet
    }

    fun forget(sheet: OpenSheet) {
        openSheets -= sheet
    }

    fun onPageOnTop() {
        hasBeenOnTop = true
    }

    fun onPageCovered() {
        openSheets.filter(OpenSheet::isLeftByATapOnThePage).forEach(OpenSheet::close)
    }
}

internal class OpenSheet(
    private val pageUnder: View,
    private val isOpenedAsThePageLeaves: Boolean,
    private val onClose: () -> Unit,
) {

    private val liftBefore: LiftedFinger? = pageUnder.lastLiftOnAPage

    val isLeftByATapOnThePage: Boolean
        get() {
            val lift: LiftedFinger? = pageUnder.lastLiftOnAPage
            return isOpenedAsThePageLeaves || (lift !== liftBefore && lift === pageUnder.lastLift)
        }

    fun close() = onClose()
}

@Composable
fun CloseWhenATapCoversThePage(onDismissRequest: () -> Unit, isDismissible: Boolean = true) {
    val sheets: SheetsOfThePage = LocalSheetsOfThePage.current ?: return
    val pageUnder: View = LocalView.current
    val close: () -> Unit by rememberUpdatedState { if (isDismissible) onDismissRequest() }

    DisposableEffect(sheets, pageUnder) {
        val sheet: OpenSheet = sheets.open(pageUnder) { close() }
        onDispose { sheets.forget(sheet) }
    }
}

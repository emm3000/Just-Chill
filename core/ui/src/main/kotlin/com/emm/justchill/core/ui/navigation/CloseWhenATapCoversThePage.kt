package com.emm.justchill.core.ui.navigation

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView

@Composable
fun CloseWhenATapCoversThePage(onDismissRequest: () -> Unit, isDismissible: Boolean = true) {
    val sheets: SheetsOfThePage = LocalSheetsOfThePage.current ?: return
    val pageUnder: View = LocalView.current
    val close: () -> Unit by rememberUpdatedState { if (isDismissible) onDismissRequest() }

    DisposableEffect(sheets, pageUnder) {
        val sheet = OpenSheet(pageUnder) { close() }
        sheets.add(sheet)
        onDispose { sheets.remove(sheet) }
    }
}

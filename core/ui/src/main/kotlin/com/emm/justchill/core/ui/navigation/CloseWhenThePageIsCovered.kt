package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

@Composable
fun CloseWhenThePageIsCovered(onDismissRequest: () -> Unit, isDismissible: Boolean = true) {
    val sheets: SheetsOfThePage = LocalSheetsOfThePage.current ?: return
    val closeIfItCan: () -> Unit by rememberUpdatedState { if (isDismissible) onDismissRequest() }

    DisposableEffect(sheets) {
        val close: () -> Unit = { closeIfItCan() }
        sheets.add(close)
        onDispose { sheets.remove(close) }
    }
}

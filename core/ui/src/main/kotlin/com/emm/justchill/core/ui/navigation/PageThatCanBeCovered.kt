package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Composable
fun PageThatCanBeCovered(isCovered: () -> Boolean, shortcutsOpened: () -> Int, content: @Composable () -> Unit) {
    val currentIsCovered: () -> Boolean by rememberUpdatedState(isCovered)
    val sheets: SheetsOfThePage = remember { SheetsOfThePage { currentIsCovered() } }
    val isCoveredNow: Boolean = isCovered()
    val shortcuts: Int = shortcutsOpened()

    LaunchedEffect(sheets, isCoveredNow, shortcuts) {
        if (isCoveredNow) sheets.onPageCovered(shortcuts) else sheets.onPageOnTop(shortcuts)
    }

    CompositionLocalProvider(LocalSheetsOfThePage provides sheets, content = content)
}

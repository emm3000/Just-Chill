package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Composable
fun PageThatCanBeCovered(isCovered: () -> Boolean, content: @Composable () -> Unit) {
    val currentIsCovered: () -> Boolean by rememberUpdatedState(isCovered)
    val sheets: SheetsOfThePage = remember { SheetsOfThePage { currentIsCovered() } }
    val isCoveredNow: Boolean = isCovered()

    LaunchedEffect(sheets, isCoveredNow) {
        if (isCoveredNow) sheets.onPageCovered() else sheets.onPageOnTop()
    }

    CompositionLocalProvider(LocalSheetsOfThePage provides sheets, content = content)
}

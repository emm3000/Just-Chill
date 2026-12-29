package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
fun rememberPageOpenerOfASheet(): (openPage: () -> Boolean) -> Boolean {
    val sheets: SheetsOfThePage? = LocalSheetsOfThePage.current

    return remember(sheets) {
        { openPage: () -> Boolean ->
            openPage().also { isOpened: Boolean -> if (isOpened) sheets?.onPageOpenedByASheet() }
        }
    }
}

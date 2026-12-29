package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Composable
internal fun rememberDismissalOfASheet(onDismissRequest: () -> Unit): () -> Unit {
    val sheets: SheetsOfThePage? = LocalSheetsOfThePage.current
    val currentOnDismissRequest: () -> Unit by rememberUpdatedState(onDismissRequest)

    return remember(sheets) {
        { if (sheets?.areUnderAPageTheyOpened != true) currentOnDismissRequest() }
    }
}

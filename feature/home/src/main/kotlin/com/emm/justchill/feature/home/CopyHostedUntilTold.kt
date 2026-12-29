package com.emm.justchill.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Composable
internal fun CopyHostedUntilTold(
    state: HomeUiState,
    onIntent: (HomeIntent) -> Unit,
    host: @Composable (page: @Composable (isBringing: Boolean, onBringCopy: () -> Unit) -> Unit) -> Unit,
    page: @Composable (isBringing: Boolean, onBringCopy: () -> Unit) -> Unit,
) {
    val currentOnIntent: (HomeIntent) -> Unit by rememberUpdatedState(onIntent)
    val currentPage: @Composable (Boolean, () -> Unit) -> Unit by rememberUpdatedState(page)
    val pageThatStays: @Composable (Boolean, () -> Unit) -> Unit = remember {
        movableContentOf { isBringing: Boolean, onBringCopy: () -> Unit -> currentPage(isBringing, onBringCopy) }
    }

    if (state.isCopyHosted) {
        host { isBringing: Boolean, onBringCopy: () -> Unit ->
            pageThatStays(isBringing, onBringCopy)
            LaunchedEffect(state.isLedgerEmpty, isBringing) {
                if (!state.isLedgerEmpty && !isBringing) currentOnIntent(HomeIntent.CopyTold)
            }
        }
    } else {
        pageThatStays(false) {}
    }
}

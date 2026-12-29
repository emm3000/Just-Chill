package com.emm.justchill.core.ui.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Stable
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone

@Stable
class NavHostBindings(
    val tabStacks: TabBackStacks,
    val snackbarHostState: SnackbarHostState,
    val platform: PlatformHostActions,
    val results: ScreenResults,
    private val onMessage: (text: String, tone: EmmSnackbarTone, isWorthReadingLater: Boolean) -> Unit,
    private val onUndoable: (text: String, pageAfterUndo: AppRoute?, undo: suspend () -> Unit) -> Unit,
) {

    fun showMessage(text: String, tone: EmmSnackbarTone, isWorthReadingLater: Boolean = true) {
        onMessage(text, tone, isWorthReadingLater)
    }

    fun showUndoable(text: String, pageAfterUndo: AppRoute?, undo: suspend () -> Unit) {
        onUndoable(text, pageAfterUndo, undo)
    }
}

package com.emm.justchill.shell

import com.emm.justchill.core.ui.navigation.AppRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class UndoNotice(
    val text: String,
    val pageAfterUndo: AppRoute? = null,
    private val undo: suspend () -> Unit,
) {

    @Suppress("TooGenericExceptionCaught")
    suspend fun tryToUndo(): Boolean = try {
        undo()
        true
    } catch (_: CancellationException) {
        currentCoroutineContext().ensureActive()
        false
    } catch (_: Exception) {
        false
    }
}

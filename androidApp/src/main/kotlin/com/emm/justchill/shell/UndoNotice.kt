package com.emm.justchill.shell

import com.emm.justchill.core.ui.navigation.AppRoute
import kotlinx.coroutines.CancellationException

internal class UndoNotice(
    val text: String,
    val pageAfterUndo: AppRoute? = null,
    private val undo: suspend () -> Unit,
) {

    @Suppress("TooGenericExceptionCaught")
    suspend fun tryToUndo(): Boolean = try {
        undo()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }
}

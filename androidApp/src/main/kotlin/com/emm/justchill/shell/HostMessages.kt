package com.emm.justchill.shell

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.atoms.showEmmSnackbar
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.CaptureRoute
import com.emm.justchill.core.ui.navigation.TabBackStacks
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Stable
internal class UnreadMessage(
    val text: String,
    val tone: EmmSnackbarTone,
    val isStillTrue: () -> Boolean,
    arrivalDepth: Int,
    val isReadError: Boolean,
) {
    var depth: Int by mutableIntStateOf(arrivalDepth)
    var wasHeld: Boolean = false
}

@Stable
internal class HostMessages(
    private val snackbarHostState: SnackbarHostState,
    private val tabStacks: TabBackStacks,
    private val unread: SnapshotStateList<UnreadMessage>,
    private val undoNotice: UndoNoticeLife,
) {

    private val currentDepth: Int
        get() = tabStacks.currentStack.size

    fun show(text: String, tone: EmmSnackbarTone, isStillTrue: () -> Boolean = { true }) {
        replaceEarlierCopy(UnreadMessage(text, tone, isStillTrue, arrivalDepth = currentDepth, isReadError = false))
    }

    fun showReadError(text: String) {
        replaceEarlierCopy(
            UnreadMessage(
                text = text,
                tone = EmmSnackbarTone.Error,
                isStillTrue = { true },
                arrivalDepth = currentDepth,
                isReadError = true,
            ),
        )
    }

    fun showUndoable(text: String, pageAfterUndo: AppRoute?, undo: suspend () -> Unit) {
        undoNotice.show(UndoNotice(text, pageAfterUndo, undo), sentFrom = tabStacks.currentRoute)
    }

    fun withdrawReadError() {
        unread.removeAll { message -> message.isReadError }
    }

    suspend fun showInTurn(): Unit = coroutineScope {
        launch { snapshotFlow { tabStacks.currentStack.toList() }.collect { holdWhatIsCovered() } }
        launch { snapshotFlow { tabStacks.currentRoute }.collect(undoNotice::followTopRoute) }
        snapshotFlow { unread.firstOrNull { message -> !message.isCovered() } }.collectLatest { message ->
            if (message != null) showUntilRead(message)
        }
    }

    private suspend fun showUntilRead(message: UnreadMessage) {
        if (!message.wasHeld || message.isStillTrue()) snackbarHostState.showEmmSnackbar(message.text, message.tone)
        unread -= message
    }

    private fun replaceEarlierCopy(arrival: UnreadMessage) {
        unread.removeAll { message ->
            message.text == arrival.text && message.tone == arrival.tone && message.isReadError == arrival.isReadError
        }
        unread += arrival
        holdWhatIsCovered()
    }

    private fun holdWhatIsCovered() {
        unread.forEach { message ->
            if (message.isCovered()) message.wasHeld = true
            message.depth = minOf(message.depth, currentDepth)
        }
    }

    private fun UnreadMessage.isCovered(): Boolean = tabStacks.currentRoute is CaptureRoute || currentDepth > depth
}

@Composable
internal fun rememberHostMessages(
    snackbarHostState: SnackbarHostState,
    tabStacks: TabBackStacks,
    undoNotice: UndoNoticeLife,
): HostMessages {
    val unread: SnapshotStateList<UnreadMessage> = retain { mutableStateListOf() }
    val messages: HostMessages = remember(snackbarHostState, tabStacks, unread, undoNotice) {
        HostMessages(snackbarHostState, tabStacks, unread, undoNotice)
    }
    LaunchedEffect(messages) { messages.showInTurn() }
    return messages
}

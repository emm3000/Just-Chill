package com.emm.justchill.shell

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.atoms.showEmmSnackbar
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.NoticeFreeRoute
import com.emm.justchill.core.ui.navigation.TabBackStacks
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

internal class UnreadMessage(val text: String, val tone: EmmSnackbarTone, val isWorthReadingLater: Boolean)

@Stable
internal class HostMessages(
    private val snackbarHostState: SnackbarHostState,
    private val tabStacks: TabBackStacks,
    private val unread: SnapshotStateList<UnreadMessage>,
    private val undoNotice: UndoNoticeLife,
) {

    private val isHolding: Boolean
        get() = tabStacks.currentRoute is NoticeFreeRoute

    fun show(text: String, tone: EmmSnackbarTone, isWorthReadingLater: Boolean = true) {
        if (isHolding && !isWorthReadingLater) return
        unread.removeAll { message -> message.text == text && message.tone == tone }
        unread += UnreadMessage(text, tone, isWorthReadingLater)
    }

    fun showUndoable(text: String, pageAfterUndo: AppRoute?, undo: suspend () -> Unit) {
        undoNotice.show(UndoNotice(text, pageAfterUndo, undo), sentFrom = tabStacks.currentRoute)
    }

    suspend fun showInTurn(): Unit = coroutineScope {
        launch { snapshotFlow { tabStacks.currentRoute }.collect(undoNotice::followTopRoute) }
        snapshotFlow { isHolding }.collectLatest { holding ->
            if (holding) unread.removeAll { message -> !message.isWorthReadingLater } else showOneByOne()
        }
    }

    private suspend fun showOneByOne() {
        snapshotFlow { unread.firstOrNull() }.filterNotNull().collectLatest { message ->
            snackbarHostState.showEmmSnackbar(message.text, message.tone)
            unread -= message
        }
    }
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

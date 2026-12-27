package com.emm.justchill.shell

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.atoms.showEmmSnackbar
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.TabBackStacks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Stable
internal class HostMessages(private val snackbarHostState: SnackbarHostState, private val scope: CoroutineScope) {

    private data class Message(val text: String, val tone: EmmSnackbarTone)

    private val waiting: MutableMap<Message, Job> = mutableMapOf()

    fun show(text: String, tone: EmmSnackbarTone) {
        val message = Message(text, tone)
        waiting.remove(message)?.cancel()
        waiting[message] = scope.launch { snackbarHostState.showEmmSnackbar(text, tone) }
    }

    fun dismissAll() {
        waiting.values.forEach { job -> job.cancel() }
        waiting.clear()
        snackbarHostState.currentSnackbarData?.dismiss()
    }
}

@Composable
internal fun rememberHostMessages(snackbarHostState: SnackbarHostState, tabStacks: TabBackStacks): HostMessages {
    val scope: CoroutineScope = rememberCoroutineScope()
    val messages: HostMessages = remember(snackbarHostState, scope) { HostMessages(snackbarHostState, scope) }

    LaunchedEffect(messages, tabStacks) {
        var previous: List<NavKey> = tabStacks.currentStack.toList()
        snapshotFlow { tabStacks.currentStack.toList() }.collect { current ->
            if (opensAPushedScreen(previous, current)) messages.dismissAll()
            previous = current
        }
    }
    return messages
}

private fun opensAPushedScreen(previous: List<NavKey>, current: List<NavKey>): Boolean {
    val isPop: Boolean = previous.take(current.size) == current
    return current.last() !is BottomBarRoute && !isPop
}

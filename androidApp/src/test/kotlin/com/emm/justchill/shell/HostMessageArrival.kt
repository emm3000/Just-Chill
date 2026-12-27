package com.emm.justchill.shell

import androidx.compose.runtime.snapshots.ObserverHandle
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.test.junit4.ComposeTestRule

private const val ARRIVAL_TIMEOUT_MILLIS: Long = 5_000L

internal fun ComposeTestRule.waitUntilTheHostReceives(text: String, send: () -> Unit) {
    var hasArrived: Boolean = false
    val observer: ObserverHandle = Snapshot.registerApplyObserver { changed, _ ->
        if (changed.any { state -> state.holdsMessage(text) }) hasArrived = true
    }
    send()
    waitForIdle()
    waitUntil(ARRIVAL_TIMEOUT_MILLIS) { hasArrived }
    observer.dispose()
    waitForIdle()
}

private fun Any.holdsMessage(text: String): Boolean =
    this is SnapshotStateList<*> && any { message -> message is UnreadMessage && message.text == text }

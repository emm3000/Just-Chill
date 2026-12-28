package com.emm.justchill.shell

import kotlinx.coroutines.CompletableDeferred

internal class HeldAnswer {

    private val released: CompletableDeferred<Unit> = CompletableDeferred()

    var isAwaited: Boolean = false
        private set

    suspend fun awaitRelease() {
        isAwaited = true
        released.await()
    }

    fun release() {
        released.complete(Unit)
    }
}

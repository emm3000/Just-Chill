package com.emm.justchill.shell

import com.emm.justchill.core.ioDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlin.coroutines.CoroutineContext

internal class HoldableIo : CoroutineDispatcher() {

    private val held: MutableList<Pair<CoroutineContext, Runnable>> = mutableListOf()
    private var isHolding: Boolean = false

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        synchronized(held) {
            if (isHolding) held += context to block else ioDispatcher.dispatch(context, block)
        }
    }

    fun hold() {
        synchronized(held) { isHolding = true }
    }

    fun release() {
        synchronized(held) {
            isHolding = false
            held.forEach { [context: CoroutineContext, block: Runnable] -> ioDispatcher.dispatch(context, block) }
            held.clear()
        }
    }
}

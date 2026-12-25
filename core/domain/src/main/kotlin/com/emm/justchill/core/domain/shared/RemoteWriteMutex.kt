package com.emm.justchill.core.domain.shared

import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class RemoteWriteMutex(private val acquireTimeout: Duration = ACQUIRE_TIMEOUT) {

    private val mutex = Mutex()

    suspend fun <T> withLock(block: suspend () -> T): T {
        acquire()
        return try {
            block()
        } finally {
            mutex.unlock()
        }
    }

    private suspend fun acquire() {
        var acquired = false
        try {
            withTimeout(acquireTimeout) {
                mutex.lock()
                acquired = true
            }
        } catch (e: TimeoutCancellationException) {
            if (acquired) mutex.unlock()
            throw DomainException.Busy("Another operation held the shared lock for over $acquireTimeout", e)
        } catch (e: CancellationException) {
            if (acquired) mutex.unlock()
            throw e
        }
    }

    private companion object {
        val ACQUIRE_TIMEOUT: Duration = 30.seconds
    }
}

package com.emm.justchill.core.backup.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.ktor.util.AttributeKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class SessionRefreshes {

    private val inFlight = Mutex()
    private val sending = Mutex()
    private var lastTokenSent: String? = null
    private val endsWaiting: MutableStateFlow<Int> = MutableStateFlow(0)
    private val requested: Channel<Unit> = Channel(Channel.CONFLATED)

    @Volatile
    var isInFront: Boolean = true

    @Volatile
    var follower: Job? = null

    val sessionBoundWork = SessionBoundWork()

    val requests: Flow<Unit> = requested.receiveAsFlow()

    fun request() {
        requested.trySend(Unit)
    }

    suspend fun <T> sendAlone(refreshToken: String?, send: suspend () -> T): T = inFlight.withLock {
        sending.withLock {
            endJobUnlessInFront()
            lastTokenSent = refreshToken
        }
        send()
    }

    suspend fun hold(block: suspend (lastTokenSent: String?) -> Unit): Unit = sending.withLock {
        coroutineScope {
            val held: Job = launch { block(lastTokenSent) }
            val interruption: Job = launch {
                endsWaiting.first { it > 0 }
                held.cancel()
            }
            held.join()
            interruption.cancel()
        }
    }

    suspend fun <T> holdToEndSession(end: suspend () -> T): T {
        endsWaiting.update { it + 1 }
        try {
            sending.lock()
        } finally {
            endsWaiting.update { it - 1 }
        }
        return try {
            end()
        } finally {
            sending.unlock()
        }
    }

    private suspend fun endJobUnlessInFront() {
        if (isInFront) return
        currentCoroutineContext().cancel()
        currentCoroutineContext().ensureActive()
    }

    companion object {

        val KEY: AttributeKey<SessionRefreshes> = AttributeKey("SessionRefreshes")
    }
}

fun SupabaseClient.sessionBoundWork(): SessionBoundWork = requireNotNull(sessionRefreshesOrNull()) {
    "keepSessionOnRefusedRefresh is not installed, so nothing tells when the session ends"
}.sessionBoundWork

@OptIn(SupabaseInternal::class)
internal fun SupabaseClient.sessionRefreshesOrNull(): SessionRefreshes? =
    httpClient.httpClient.attributes.getOrNull(SessionRefreshes.KEY)

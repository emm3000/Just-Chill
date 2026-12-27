package com.emm.justchill.core.backup.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.ktor.util.AttributeKey
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class SessionRefreshes {

    private val inFlight = Mutex()
    private val sending = Mutex()
    private var lastTokenSent: String? = null
    private val requested: Channel<Unit> = Channel(Channel.CONFLATED)

    @Volatile
    var isInFront: Boolean = true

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

    suspend fun hold(block: suspend (lastTokenSent: String?) -> Unit): Unit = sending.withLock { block(lastTokenSent) }

    private suspend fun endJobUnlessInFront() {
        if (isInFront) return
        currentCoroutineContext().cancel()
        currentCoroutineContext().ensureActive()
    }

    companion object {

        val KEY: AttributeKey<SessionRefreshes> = AttributeKey("SessionRefreshes")
    }
}

@OptIn(SupabaseInternal::class)
internal fun SupabaseClient.sessionRefreshesOrNull(): SessionRefreshes? =
    httpClient.httpClient.attributes.getOrNull(SessionRefreshes.KEY)

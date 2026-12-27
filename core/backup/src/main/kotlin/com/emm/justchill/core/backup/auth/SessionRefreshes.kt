package com.emm.justchill.core.backup.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.ktor.util.AttributeKey
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class SessionRefreshes {

    private val sending = Mutex()
    private var lastTokenSent: String? = null
    private val requested: Channel<Unit> = Channel(Channel.CONFLATED)

    val requests: Flow<Unit> = requested.receiveAsFlow()

    fun request() {
        requested.trySend(Unit)
    }

    suspend fun markSent(refreshToken: String?): Unit = sending.withLock { lastTokenSent = refreshToken }

    suspend fun holdUnlessSent(refreshToken: String, block: suspend () -> Unit): Unit = sending.withLock {
        if (refreshToken != lastTokenSent) block()
    }

    companion object {

        val KEY: AttributeKey<SessionRefreshes> = AttributeKey("SessionRefreshes")
    }
}

@OptIn(SupabaseInternal::class)
internal fun SupabaseClient.sessionRefreshesOrNull(): SessionRefreshes? =
    httpClient.httpClient.attributes.getOrNull(SessionRefreshes.KEY)

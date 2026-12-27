package com.emm.justchill.core.backup.auth

import io.ktor.client.call.HttpClientCall
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import kotlinx.coroutines.currentCoroutineContext
import java.io.IOException
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

fun keepSessionOnRefusedRefresh(clock: Clock): ClientPlugin<Unit> = createClientPlugin("KeepSessionOnRefusedRefresh") {
    val serverWait = ServerWait(clock)
    on(Send) { request ->
        if (!request.isSessionRefresh()) return@on proceed(request)
        if (currentCoroutineContext()[RefreshLeftToSession] != null) {
            throw IOException("Only the session refreshes itself, never a request that found its token expired")
        }
        if (serverWait.isRunning()) throw IOException("The auth server asked to wait before the next refresh")
        val call: HttpClientCall = proceed(request)
        if (call.response.isPassingRefusal()) {
            serverWait.start(call.response.retryAfter())
            throw IOException("The auth server refused the refresh for now: HTTP ${call.response.status.value}")
        }
        call
    }
}

private class ServerWait(private val clock: Clock) {

    @Volatile
    private var window: OpenEndRange<Instant>? = null

    fun start(duration: Duration) {
        val now: Instant = clock.now()
        window = now..<now + duration.coerceAtMost(LONGEST_SERVER_WAIT)
    }

    fun isRunning(): Boolean = window?.contains(clock.now()) == true
}

private val LONGEST_SERVER_WAIT: Duration = 5.minutes

private val PASSING_CLIENT_ERRORS: Set<HttpStatusCode> = setOf(
    HttpStatusCode.PaymentRequired,
    HttpStatusCode.RequestTimeout,
    HttpStatusCode.Conflict,
    HttpStatusCode.TooManyRequests,
)

private fun HttpRequestBuilder.isSessionRefresh(): Boolean =
    url.encodedPath.endsWith("/auth/v1/token") && url.parameters["grant_type"] == "refresh_token"

private fun HttpResponse.isPassingRefusal(): Boolean =
    status >= HttpStatusCode.InternalServerError || status in PASSING_CLIENT_ERRORS

private fun HttpResponse.retryAfter(): Duration =
    headers[HttpHeaders.RetryAfter]?.toLongOrNull()?.seconds ?: Duration.ZERO

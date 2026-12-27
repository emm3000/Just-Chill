package com.emm.justchill.core.backup.auth

import io.ktor.client.call.HttpClientCall
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.encodedPath
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

fun keepSessionOnRefusedRefresh(clock: Clock): ClientPlugin<Unit> = createClientPlugin("KeepSessionOnRefusedRefresh") {
    val serverWait = ServerWait(clock)
    val refreshes = SessionRefreshes()
    client.attributes.put(SessionRefreshes.KEY, refreshes)
    on(Send) { request ->
        if (!request.isSessionRefresh()) return@on proceed(request)
        if (currentCoroutineContext()[RefreshLeftToSession] != null) {
            throw IOException("Only the session refreshes itself, never a request that found its token expired")
        }
        refreshes.sendAlone(request.refreshTokenOrNull()) {
            if (serverWait.isRunning()) throw IOException("The auth server asked to wait before the next refresh")
            val call: HttpClientCall = proceedUntilUnwound(request)
            if (call.response.isPassingRefusal()) {
                serverWait.start(call.response.retryAfter())
                throw IOException("The auth server refused the refresh for now: HTTP ${call.response.status.value}")
            }
            call
        }
    }
}

private suspend fun Send.Sender.proceedUntilUnwound(request: HttpRequestBuilder): HttpClientCall = try {
    proceed(request)
} catch (e: CancellationException) {
    withContext(NonCancellable) { request.executionContext.children.toList().joinAll() }
    throw e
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

private fun HttpRequestBuilder.refreshTokenOrNull(): String? {
    val json: String = (body as? TextContent)?.text ?: return null
    return Json.parseToJsonElement(json).jsonObject["refresh_token"]?.jsonPrimitive?.contentOrNull
}

private fun HttpResponse.isPassingRefusal(): Boolean =
    status >= HttpStatusCode.InternalServerError || status in PASSING_CLIENT_ERRORS

private fun HttpResponse.retryAfter(): Duration =
    headers[HttpHeaders.RetryAfter]?.toLongOrNull()?.seconds ?: Duration.ZERO

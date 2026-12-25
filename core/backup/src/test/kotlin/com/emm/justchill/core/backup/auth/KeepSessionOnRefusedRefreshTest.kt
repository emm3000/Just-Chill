package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.event.AuthEvent
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import io.github.jan.supabase.auth.status.SessionStatus as SupabaseSessionStatus

@OptIn(SupabaseInternal::class, SupabaseExperimental::class)
class KeepSessionOnRefusedRefreshTest {

    private val requests: AtomicInteger = AtomicInteger(0)
    private val clients: MutableList<SupabaseClient> = CopyOnWriteArrayList()
    private val clock = MovableClock()

    @After
    fun stopRetrying() {
        clients.forEach { it.auth.authScope.cancel() }
    }

    @Test
    fun `a refresh refused for a passing reason keeps the account signed in`() = runTest {
        val passing: List<Int> = listOf(402, 408, 409, 429, 501, 505, 540, 544)

        val signedOut: List<Int> = passing.filter { code ->
            openedWithExpiredSession { refuse(code) }.settledDomainStatus() != SIGNED_IN
        }

        assertEquals(emptyList(), signedOut)
    }

    @Test
    fun `a refresh refused for good signs the account out`() = runTest {
        val final: List<Int> = listOf(400, 401, 403, 404, 422)

        val signedIn: List<Int> = final.filter { code ->
            openedWithExpiredSession { refuse(code) }.settledDomainStatus() != SessionStatus.NotAuthenticated
        }

        assertEquals(emptyList(), signedIn)
    }

    @Test
    fun `a refused refresh is sent again with nobody touching the app`() = runTest {
        val client: SupabaseClient = openedWithExpiredSession { attempt ->
            if (attempt == 1) refuse(TOO_MANY_REQUESTS) else grantSession(USER)
        }

        client.awaitRefreshedSession()

        assertEquals(NEXT_REFRESH_TOKEN, client.auth.sessionManager.loadSession().refreshToken)
    }

    @Test
    fun `no refresh is sent before the time the server asked for`() = runTest {
        val client: SupabaseClient = openedWithExpiredSession { refuse(TOO_MANY_REQUESTS, retryAfter = "60") }

        clock.moveBy(59.seconds)
        client.awaitFailedRefreshes(FAILURES_OF_A_LONG_REFUSAL)

        assertEquals(1, requests.get())
    }

    @Test
    fun `the refresh goes out once the time the server asked for has passed`() = runTest {
        val client: SupabaseClient = openedWithExpiredSession { attempt ->
            if (attempt == 1) refuse(TOO_MANY_REQUESTS, retryAfter = "60") else grantSession(USER)
        }
        client.awaitFailedRefreshes(FAILURES_OF_A_LONG_REFUSAL)

        clock.moveBy(60.seconds)

        assertEquals(NEXT_REFRESH_TOKEN, client.awaitRefreshedSession().refreshToken)
    }

    @Test
    fun `a server that asks for an endless wait is asked again after five minutes`() = runTest(timeout = HANG_BOUND) {
        val client: SupabaseClient = openedWithExpiredSession { attempt ->
            if (attempt == 1) refuse(TOO_MANY_REQUESTS, retryAfter = "999999999999") else grantSession(USER)
        }
        client.awaitFailedRefreshes(FAILURES_OF_A_LONG_REFUSAL)

        clock.moveBy(5.minutes)

        assertEquals(NEXT_REFRESH_TOKEN, client.awaitRefreshedSession().refreshToken)
    }

    @Test
    fun `a clock set back does not hold the refresh`() = runTest {
        val client: SupabaseClient = openedWithExpiredSession { attempt ->
            if (attempt == 1) refuse(TOO_MANY_REQUESTS, retryAfter = "60") else grantSession(USER)
        }
        client.awaitFailedRefreshes(FAILURES_OF_A_LONG_REFUSAL)

        clock.moveBy(-24.hours)

        assertEquals(NEXT_REFRESH_TOKEN, client.awaitRefreshedSession().refreshToken)
    }

    @Test
    fun `signing out while the refresh is refused leaves no retry to bring the account back`() = runTest {
        val client: SupabaseClient = openedWithExpiredSession { refuse(TOO_MANY_REQUESTS) }
        client.awaitFailedRefreshes(1)

        DefaultAuthRepository(client).signOut()

        assertEquals(SessionStatus.NotAuthenticated, client.settledDomainStatus())
        assertFalse(client.auth.isAutoRefreshRunning)
    }

    @Test
    fun `signing in to another account does not wait for the refused refresh`() = runTest {
        val client: SupabaseClient = openedWithExpiredSession { attempt ->
            if (attempt == 1) refuse(TOO_MANY_REQUESTS, retryAfter = "60") else grantSession(OTHER_USER)
        }

        DefaultAuthRepository(client).signIn("other@example.com", "password")

        assertEquals(SessionStatus.Authenticated(OTHER_USER), client.settledDomainStatus())
        assertEquals(OTHER_USER.userId, client.auth.sessionManager.loadSession().user?.id)
    }

    @Test
    fun `a sign-in refused by the rate limit is not reported as a lost connection`() = runTest {
        val client: SupabaseClient = client { refuse(TOO_MANY_REQUESTS) }

        assertFailsWith<DomainException.Unauthorized> {
            DefaultAuthRepository(client).signIn("user@example.com", "password")
        }
    }

    private suspend fun SupabaseClient.settledDomainStatus(): SessionStatus =
        DefaultAuthRepository(this).sessionStatus.first { it !is SessionStatus.Initializing }

    private suspend fun SupabaseClient.awaitRefreshedSession(): UserSession {
        val signedIn: SupabaseSessionStatus = auth.sessionStatus.first { it is SupabaseSessionStatus.Authenticated }
        return (signedIn as SupabaseSessionStatus.Authenticated).session
    }

    private suspend fun SupabaseClient.awaitFailedRefreshes(count: Int) {
        auth.events.filterIsInstance<AuthEvent.RefreshFailure>().take(count).toList()
    }

    private suspend fun openedWithExpiredSession(
        answer: MockRequestHandleScope.(attempt: Int) -> HttpResponseData,
    ): SupabaseClient {
        val client: SupabaseClient = client(answer)
        client.auth.sessionManager.saveSession(expiredSession())
        SessionAutoRefresh(client.auth, Clock.System).follow(emptyFlow())
        return client
    }

    private fun client(answer: MockRequestHandleScope.(attempt: Int) -> HttpResponseData): SupabaseClient =
        createSupabaseClient(supabaseUrl = "https://project.supabase.co", supabaseKey = "test-anon-key") {
            httpEngine = MockEngine { answer(requests.incrementAndGet()) }
            httpConfig { install(keepSessionOnRefusedRefresh(clock)) }
            install(Auth) {
                sessionManager = MemorySessionManager()
                codeVerifierCache = MemoryCodeVerifierCache()
                retryDelay = 10.milliseconds
                autoLoadFromStorage = false
                autoSetupPlatform = false
                enableLifecycleCallbacks = false
            }
        }.also { clients += it }

    private fun MockRequestHandleScope.refuse(code: Int, retryAfter: String? = null): HttpResponseData {
        val contentType: Pair<String, List<String>> = HttpHeaders.ContentType to listOf("application/json")
        val wait: List<Pair<String, List<String>>> = listOfNotNull(
            retryAfter?.let { HttpHeaders.RetryAfter to listOf(it) },
        )
        return respond(
            content = """{"code":$code,"error_code":"refused","msg":"refused"}""",
            status = HttpStatusCode.fromValue(code),
            headers = headersOf(contentType, *wait.toTypedArray()),
        )
    }

    private fun MockRequestHandleScope.grantSession(user: AuthUser): HttpResponseData = respond(
        content = """{"access_token":"new-access-token","refresh_token":"$NEXT_REFRESH_TOKEN","expires_in":3600,""" +
            """"token_type":"bearer","user":{"id":"${user.userId}","aud":"authenticated","email":"${user.email}"}}""",
        headers = headersOf(HttpHeaders.ContentType, "application/json"),
    )

    private fun expiredSession(): UserSession = UserSession(
        accessToken = "access-token",
        refreshToken = "refresh-token",
        expiresIn = 3600L,
        tokenType = "bearer",
        user = UserInfo(id = USER.userId, aud = "authenticated", email = USER.email),
        expiresAt = Clock.System.now() - 1.hours,
    )

    private class MovableClock : Clock {

        @Volatile
        private var now: Instant = Instant.parse("2026-08-14T12:00:00Z")

        fun moveBy(duration: Duration) {
            now += duration
        }

        override fun now(): Instant = now
    }

    private companion object {

        const val TOO_MANY_REQUESTS: Int = 429
        const val FAILURES_OF_A_LONG_REFUSAL: Int = 5
        const val NEXT_REFRESH_TOKEN: String = "next-refresh-token"

        val USER = AuthUser(userId = "user-1", email = "user@example.com")
        val OTHER_USER = AuthUser(userId = "user-2", email = "other@example.com")
        val SIGNED_IN = SessionStatus.Authenticated(USER)
    }
}

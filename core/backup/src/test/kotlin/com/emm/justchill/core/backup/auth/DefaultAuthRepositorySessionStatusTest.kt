package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.auth.SignOutResult
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import io.github.jan.supabase.auth.status.SessionStatus as SupabaseSessionStatus

@OptIn(SupabaseInternal::class)
class DefaultAuthRepositorySessionStatusTest {

    private val clients: MutableList<SupabaseClient> = mutableListOf()

    @After
    fun stopRetrying() {
        clients.forEach { it.auth.authScope.cancel() }
    }

    @Test
    fun `an expired session that cannot reach the server is still signed in`() = runTest {
        val client: SupabaseClient = openedWithExpiredSession { throw IOException("network is unreachable") }

        assertEquals(SIGNED_IN, client.settledDomainStatus())
    }

    @Test
    fun `an expired session the server fails to refresh is still signed in`() = runTest {
        val client: SupabaseClient = openedWithExpiredSession {
            respond("{}", HttpStatusCode.ServiceUnavailable, JSON)
        }

        assertEquals(SIGNED_IN, client.settledDomainStatus())
    }

    @Test
    fun `an expired session the server rejects is signed out`() = runTest {
        val client: SupabaseClient = openedWithExpiredSession {
            respond(REVOKED_TOKEN, HttpStatusCode.BadRequest, JSON)
        }

        assertEquals(SessionStatus.NotAuthenticated, client.settledDomainStatus())
    }

    @Test
    fun `a refresh that keeps failing reports the account once`() = runTest(timeout = HANG_BOUND) {
        val sessions = CountedSessionManager()
        val answers: Channel<HttpStatusCode> = Channel(Channel.UNLIMITED)
        answers.send(HttpStatusCode.ServiceUnavailable)
        val client: SupabaseClient = openedWithExpiredSession(sessions) {
            respond(REVOKED_TOKEN, answers.receive(), JSON)
        }
        val readsOnOpening: Int = sessions.reads.value
        val statuses: MutableList<SessionStatus> = mutableListOf()
        val recording: Job = launch {
            DefaultAuthRepository(client).sessionStatus.onEach { statuses += it }
                .first { it is SessionStatus.NotAuthenticated }
        }

        repeat(FAILURES_AFTER_THE_FIRST) { failuresRead: Int ->
            sessions.reads.first { it > readsOnOpening + failuresRead }
            answers.send(HttpStatusCode.ServiceUnavailable)
        }
        sessions.reads.first { it > readsOnOpening + FAILURES_AFTER_THE_FIRST }
        answers.send(HttpStatusCode.BadRequest)
        recording.join()

        assertEquals(listOf(SIGNED_IN, SessionStatus.NotAuthenticated), statuses)
    }

    @Test
    fun `a refresh that fails after a sign-out does not bring the account back`() = runTest {
        val client: SupabaseClient = openedWithExpiredSession { throw IOException("network is unreachable") }
        val lateFailure: SupabaseSessionStatus = client.auth.sessionStatus.first {
            it is SupabaseSessionStatus.RefreshFailure
        }
        DefaultAuthRepository(client).signOut()

        client.auth.setSessionStatus(lateFailure)

        assertEquals(SessionStatus.NotAuthenticated, client.settledDomainStatus())
    }

    @Test
    fun `a refresh that fails after an account switch shows the new account`() = runTest {
        val client: SupabaseClient = openedWithExpiredSession { throw IOException("network is unreachable") }
        val lateFailure: SupabaseSessionStatus = client.auth.sessionStatus.first {
            it is SupabaseSessionStatus.RefreshFailure
        }
        client.auth.importSession(session(OTHER_USER, expiresAt = Clock.System.now() + 1.hours))

        client.auth.setSessionStatus(lateFailure)

        assertEquals(SessionStatus.Authenticated(OTHER_USER), client.settledDomainStatus())
    }

    @Test
    fun `signing out with an unrefreshed session does not claim the server revoked it`() = runTest {
        val client: SupabaseClient = openedWithExpiredSession { throw IOException("network is unreachable") }
        client.auth.sessionStatus.first { it is SupabaseSessionStatus.RefreshFailure }

        assertEquals(SignOutResult.LocalOnly, DefaultAuthRepository(client).signOut())
    }

    private suspend fun SupabaseClient.settledDomainStatus(): SessionStatus =
        DefaultAuthRepository(this).sessionStatus.first { it !is SessionStatus.Initializing }

    private suspend fun openedWithExpiredSession(
        sessions: SessionManager = MemorySessionManager(),
        refresh: suspend MockRequestHandleScope.() -> HttpResponseData,
    ): SupabaseClient {
        val client: SupabaseClient = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "test-anon-key",
        ) {
            httpEngine = MockEngine { refresh() }
            httpConfig { install(keepSessionOnRefusedRefresh(Clock.System)) }
            install(Auth) {
                sessionManager = sessions
                codeVerifierCache = MemoryCodeVerifierCache()
                retryDelay = 10.milliseconds
                autoLoadFromStorage = false
                autoSetupPlatform = false
                enableLifecycleCallbacks = false
            }
        }
        clients += client
        client.auth.sessionManager.saveSession(session(USER, expiresAt = Clock.System.now() - 1.hours))
        SessionAutoRefresh(client.auth, Clock.System).follow(emptyFlow())
        return client.settled()
    }

    private fun session(user: AuthUser, expiresAt: Instant): UserSession = UserSession(
        accessToken = "access-token",
        refreshToken = "refresh-token",
        expiresIn = 3600L,
        tokenType = "bearer",
        user = UserInfo(id = user.userId, aud = "authenticated", email = user.email),
        expiresAt = expiresAt,
    )

    private class CountedSessionManager(private val stored: SessionManager = MemorySessionManager()) :
        SessionManager by stored {

        val reads: MutableStateFlow<Int> = MutableStateFlow(0)

        override suspend fun loadSession(): UserSession = stored.loadSession().also { reads.update { it + 1 } }
    }

    private companion object {

        const val FAILURES_AFTER_THE_FIRST: Int = 4

        const val REVOKED_TOKEN: String =
            """{"code":400,"error_code":"refresh_token_not_found","msg":"Invalid Refresh Token"}"""

        val JSON: Headers = headersOf(HttpHeaders.ContentType, "application/json")

        val USER = AuthUser(userId = "user-1", email = "user@example.com")
        val OTHER_USER = AuthUser(userId = "user-2", email = "other@example.com")

        val SIGNED_IN = SessionStatus.Authenticated(USER)
    }
}

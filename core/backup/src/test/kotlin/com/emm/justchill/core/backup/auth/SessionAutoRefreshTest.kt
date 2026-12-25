package com.emm.justchill.core.backup.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

// The Auth plugin is real: what these tests pin is how supabase-kt's session and refresh job react.
@OptIn(SupabaseInternal::class)
class SessionAutoRefreshTest {

    private var refreshAnswer: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    @Test
    fun `leaving the app keeps the session signed in`() = runTest {
        val auth: Auth = signedInAuth(liveSession)

        SessionAutoRefresh(auth, Clock.System).follow(flowOf(false))

        assertEquals(liveSession, auth.currentSessionOrNull())
    }

    @Test
    fun `leaving the app stops the scheduled refresh`() = runTest {
        val auth: Auth = signedInAuth(liveSession)

        SessionAutoRefresh(auth, Clock.System).follow(flowOf(false))

        assertFalse(auth.isAutoRefreshRunning)
    }

    @Test
    fun `coming back with an expired session refreshes it`() = runTest {
        val auth: Auth = signedInAuth(liveSession)
        val autoRefresh = SessionAutoRefresh(auth, Clock.System)
        autoRefresh.follow(flowOf(false))
        auth.importSession(expiredSession, autoRefresh = false)

        autoRefresh.follow(flowOf(true))

        assertEquals(REFRESHED_TOKEN, auth.awaitLiveSession().accessToken)
    }

    @Test
    fun `an expired session never reads as signed in while it is refreshed`() = runTest {
        val auth: Auth = signedInAuth(liveSession)
        val autoRefresh = SessionAutoRefresh(auth, Clock.System)
        autoRefresh.follow(flowOf(false))
        auth.importSession(expiredSession, autoRefresh = false)
        refreshAnswer = CompletableDeferred()

        autoRefresh.follow(flowOf(true))

        assertEquals(SessionStatus.Initializing, auth.sessionStatus.value)
    }

    @Test
    fun `a refresh that was still scheduled does not hide an expired session`() = runTest {
        val auth: Auth = signedInAuth(liveSession)
        auth.setSessionStatus(SessionStatus.Authenticated(expiredSession))
        auth.sessionManager.saveSession(expiredSession)

        SessionAutoRefresh(auth, Clock.System).follow(flowOf(true))

        assertEquals(REFRESHED_TOKEN, auth.awaitLiveSession().accessToken)
    }

    @Test
    fun `coming back with a live session schedules its refresh again`() = runTest {
        val auth: Auth = signedInAuth(liveSession)

        SessionAutoRefresh(auth, Clock.System).follow(flowOf(false, true))

        assertTrue(auth.isAutoRefreshRunning)
    }

    @Test
    fun `coming back with a live session keeps it signed in throughout`() = runTest {
        val auth: Auth = signedInAuth(liveSession)
        val statuses: MutableList<SessionStatus> = mutableListOf()
        val recording: Job = launch(Dispatchers.Unconfined) { auth.sessionStatus.toList(statuses) }

        SessionAutoRefresh(auth, Clock.System).follow(flowOf(false, true))
        recording.cancel()

        assertTrue(statuses.all { it is SessionStatus.Authenticated }, "the session was dropped: $statuses")
    }

    @Test
    fun `a refresh that failed is tried again on return`() = runTest {
        val auth: Auth = signedInAuth(liveSession)
        val autoRefresh = SessionAutoRefresh(auth, Clock.System)
        autoRefresh.follow(flowOf(false))
        auth.sessionManager.saveSession(expiredSession)
        auth.setSessionStatus(SessionStatus.RefreshFailure(RefreshFailureCause.NetworkError(IOException("offline"))))

        autoRefresh.follow(flowOf(true))

        assertEquals(REFRESHED_TOKEN, auth.awaitLiveSession().accessToken)
    }

    @Test
    fun `coming back signed out stays signed out`() = runTest {
        val auth: Auth = client().auth

        SessionAutoRefresh(auth, Clock.System).follow(flowOf(false, true))

        assertIs<SessionStatus.NotAuthenticated>(auth.sessionStatus.value)
    }

    @Test
    fun `an expired session with nothing stored ends signed out`() = runTest {
        val auth: Auth = signedInAuth(liveSession)
        val autoRefresh = SessionAutoRefresh(auth, Clock.System)
        autoRefresh.follow(flowOf(false))
        auth.setSessionStatus(SessionStatus.Authenticated(expiredSession))
        auth.sessionManager.deleteSession()

        autoRefresh.follow(flowOf(true))

        assertIs<SessionStatus.NotAuthenticated>(auth.sessionStatus.value)
    }

    @Test
    fun `a client that keeps the library's own callbacks is refused`() {
        val auth: Auth = client(libraryCallbacks = true).auth

        assertFailsWith<IllegalArgumentException> { SessionAutoRefresh(auth, Clock.System) }
    }

    private suspend fun signedInAuth(session: UserSession): Auth {
        val auth: Auth = client().auth
        auth.awaitInitialization()
        auth.importSession(session)
        return auth
    }

    private suspend fun Auth.awaitLiveSession(): UserSession {
        val signedIn: SessionStatus = sessionStatus.first {
            it is SessionStatus.Authenticated && it.session.expiresAt > Clock.System.now()
        }
        return (signedIn as SessionStatus.Authenticated).session
    }

    private fun client(libraryCallbacks: Boolean = false): SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://project.supabase.co",
        supabaseKey = "test-anon-key",
    ) {
        httpEngine = MockEngine {
            refreshAnswer.await()
            respond(REFRESH_RESPONSE, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }
        install(Auth) {
            sessionManager = MemorySessionManager()
            codeVerifierCache = MemoryCodeVerifierCache()
            enableLifecycleCallbacks = libraryCallbacks
            autoSetupPlatform = !libraryCallbacks
        }
    }

    private companion object {

        const val REFRESHED_TOKEN = "refreshed-access-token"

        const val REFRESH_RESPONSE =
            """{"access_token":"$REFRESHED_TOKEN","refresh_token":"next-refresh-token","expires_in":3600,""" +
                """"token_type":"bearer","user":{"id":"user-1","aud":"authenticated"}}"""

        val liveSession: UserSession = session(expiresAt = Clock.System.now() + 1.hours)
        val expiredSession: UserSession = session(expiresAt = Clock.System.now() - 1.hours)

        fun session(expiresAt: Instant): UserSession = UserSession(
            accessToken = "access-token",
            refreshToken = "refresh-token",
            expiresIn = 3600L,
            tokenType = "bearer",
            user = UserInfo(id = "user-1", aud = "authenticated", email = "user@example.com"),
            expiresAt = expiresAt,
        )
    }
}

package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.domain.auth.AuthUser
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private typealias RefreshAnswer = suspend MockRequestHandleScope.(attempt: Int) -> HttpResponseData

@OptIn(SupabaseInternal::class)
class SessionAboutToExpireTest {

    private val attempts: MutableStateFlow<Int> = MutableStateFlow(0)
    private val inFlight: MutableStateFlow<Int> = MutableStateFlow(0)
    private val mostInFlight: MutableStateFlow<Int> = MutableStateFlow(0)
    private val isReachable: MutableStateFlow<Boolean> = MutableStateFlow(false)
    private val clients: MutableList<SupabaseClient> = mutableListOf()

    @After
    fun stopRetrying() {
        clients.forEach { it.auth.authScope.cancel() }
    }

    @Test
    fun `leaving the app with no network stops the retries`() = runTest {
        assertEquals(0, attemptsAfterLeaving(offline))
    }

    @Test
    fun `leaving the app while the refresh is refused stops the retries`() = runTest {
        assertEquals(0, attemptsAfterLeaving(refused))
    }

    @Test
    fun `coming back resumes the retries one at a time`() = runTest {
        val auth: Auth = authWithStored(aboutToExpire) { attempt ->
            delay(ROUND_TRIP)
            offline(attempt)
        }

        SessionAutoRefresh(auth, Clock.System).follow(
            flow {
                emit(true)
                attempts.first { it >= 2 }
                emit(false)
                inFlight.first { it == 0 }
                val attemptsOnReturn: Int = attempts.value
                emit(true)
                attempts.first { it >= attemptsOnReturn + 2 }
            },
        )

        assertEquals(1, mostInFlight.value)
    }

    @Test
    fun `opening the app sends no second refresh beside the first`() = runTest {
        val auth: Auth = authWithStored(aboutToExpire) { awaitCancellation() }

        SessionAutoRefresh(auth, Clock.System).follow(flowOf(true, true))
        attempts.first { it >= 1 }
        outlastSeveralRetries()

        assertEquals(1, attempts.value)
    }

    @Test
    fun `a retry that gets through replaces the old token`() = runTest {
        val auth: Auth = authWithStored(aboutToExpire) { attempt ->
            if (attempt == 1) offline(attempt) else respond(sessionJson(USER), headers = JSON)
        }

        SessionAutoRefresh(auth, Clock.System).follow(emptyFlow())

        auth.sessionStatus.first { it is SessionStatus.Authenticated && it.session.accessToken == NEW_TOKEN }
        assertEquals(NEW_TOKEN, auth.sessionManager.loadSession().accessToken)
    }

    @Test
    fun `an expired token is never signed in while its first refresh runs`() = runTest {
        val auth: Auth = authWithStored(session(expiresAt = Clock.System.now() - 1.hours)) { awaitCancellation() }
        val signedInUsers: List<String?> = backgroundScope.recordSignedInUsers(auth)

        backgroundScope.launch { SessionAutoRefresh(auth, Clock.System).follow(emptyFlow()) }
        attempts.first { it >= 1 }

        assertEquals(emptyList(), signedInUsers)
    }

    @Test
    fun `signing out leaves no retry to bring the account back`() = runTest {
        val auth: Auth = retrying()

        DefaultAuthRepository(clients.single()).signOut()
        val signedInUsers: List<String?> = backgroundScope.recordSignedInUsers(auth)
        isReachable.value = true
        outlastSeveralRetries()

        assertEquals(emptyList(), signedInUsers)
    }

    @Test
    fun `deleting the account leaves no retry to bring it back`() = runTest {
        val auth: Auth = retrying()

        DefaultAuthRepository(clients.single()).deleteAccount()
        val signedInUsers: List<String?> = backgroundScope.recordSignedInUsers(auth)
        isReachable.value = true
        outlastSeveralRetries()

        assertEquals(emptyList(), signedInUsers)
    }

    @Test
    fun `signing in to another account leaves no retry to bring the old one back`() = runTest {
        val auth: Auth = retrying()

        DefaultAuthRepository(clients.single()).signIn("other@example.com", "password")
        val signedInUsers: List<String?> = backgroundScope.recordSignedInUsers(auth)
        isReachable.value = true
        outlastSeveralRetries()

        assertEquals(listOf<String?>(OTHER_USER.userId), signedInUsers)
    }

    private fun CoroutineScope.recordSignedInUsers(auth: Auth): List<String?> {
        val users: MutableList<String?> = CopyOnWriteArrayList()
        launch(Dispatchers.Unconfined) {
            auth.sessionStatus.filterIsInstance<SessionStatus.Authenticated>().collect { users += it.session.user?.id }
        }
        return users
    }

    private suspend fun attemptsAfterLeaving(answer: RefreshAnswer): Int {
        val auth: Auth = authWithStored(aboutToExpire, answer)
        SessionAutoRefresh(auth, Clock.System).follow(
            flow {
                emit(true)
                attempts.first { it >= 2 }
                emit(false)
            },
        )
        inFlight.first { it == 0 }
        val attemptsOnLeaving: Int = attempts.value
        outlastSeveralRetries()
        return attempts.value - attemptsOnLeaving
    }

    private suspend fun retrying(): Auth {
        val auth: Auth = authWithStored(aboutToExpire) { attempt ->
            if (isReachable.value) respond(sessionJson(USER), headers = JSON) else offline(attempt)
        }
        SessionAutoRefresh(auth, Clock.System).follow(emptyFlow())
        attempts.first { it >= 2 }
        return auth
    }

    private suspend fun outlastSeveralRetries(): Unit = withContext(Dispatchers.Default) { delay(RETRY_DELAY * 20) }

    private suspend fun authWithStored(session: UserSession, answer: RefreshAnswer): Auth {
        val client: SupabaseClient = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "test-anon-key",
        ) {
            httpEngine = MockEngine { request -> if (request.isRefresh()) refresh(answer) else accept(request) }
            httpConfig { install(keepSessionOnRefusedRefresh(Clock.System)) }
            install(Auth) {
                sessionManager = MemorySessionManager()
                codeVerifierCache = MemoryCodeVerifierCache()
                retryDelay = RETRY_DELAY
                autoLoadFromStorage = false
                autoSetupPlatform = false
                enableLifecycleCallbacks = false
            }
            install(Postgrest)
        }
        clients += client
        client.auth.sessionManager.saveSession(session)
        return client.auth
    }

    private suspend fun MockRequestHandleScope.refresh(answer: RefreshAnswer): HttpResponseData {
        inFlight.update { it + 1 }
        mostInFlight.update { maxOf(it, inFlight.value) }
        attempts.update { it + 1 }
        return try {
            answer(attempts.value)
        } finally {
            inFlight.update { it - 1 }
        }
    }

    private fun MockRequestHandleScope.accept(request: HttpRequestData): HttpResponseData {
        val body: String = if (request.url.encodedPath.endsWith("/token")) sessionJson(OTHER_USER) else "{}"
        return respond(body, headers = JSON)
    }

    private fun HttpRequestData.isRefresh(): Boolean = url.parameters["grant_type"] == "refresh_token"

    private companion object {

        const val NEW_TOKEN: String = "new-access-token"

        val RETRY_DELAY: Duration = 10.milliseconds
        val ROUND_TRIP: Duration = 5.milliseconds
        val JSON: Headers = headersOf(HttpHeaders.ContentType, "application/json")
        val USER = AuthUser(userId = "user-1", email = "user@example.com")
        val OTHER_USER = AuthUser(userId = "user-2", email = "other@example.com")

        val offline: RefreshAnswer = { throw IOException("network is unreachable") }
        val refused: RefreshAnswer = { respond("{}", HttpStatusCode.TooManyRequests, JSON) }

        val aboutToExpire: UserSession = session(expiresAt = Clock.System.now() + 5.minutes)

        fun session(expiresAt: Instant): UserSession = UserSession(
            accessToken = "access-token",
            refreshToken = "refresh-token",
            expiresIn = 3600L,
            tokenType = "bearer",
            user = UserInfo(id = USER.userId, aud = "authenticated", email = USER.email),
            expiresAt = expiresAt,
        )

        fun sessionJson(user: AuthUser): String =
            """{"access_token":"$NEW_TOKEN","refresh_token":"next-refresh-token","expires_in":3600,""" +
                """"token_type":"bearer","user":{"id":"${user.userId}","aud":"authenticated"}}"""
    }
}

package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.backup.SupabaseBackupObjectStore
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.resumable.MemoryResumableCache
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

@OptIn(SupabaseInternal::class, SupabaseExperimental::class)
class ExpiredBeforeRefreshTest {

    private val refreshes = RefreshEndpoint()
    private var following: Job = Job()
    private val isInForeground: MutableStateFlow<Boolean> = MutableStateFlow(true)
    private val bearersSent: MutableList<String?> = CopyOnWriteArrayList()
    private val clients: MutableList<SupabaseClient> = CopyOnWriteArrayList()
    private val granted: RefreshAnswer = { respond(sessionJson(OWNER_ID), headers = JSON) }

    @After
    fun stopRefreshing(): Unit = clients.forEach { it.auth.authScope.cancel() }

    @Test
    fun `a refused storage call has the session refreshed at once`() = runTest(timeout = HANG_BOUND) {
        val client: SupabaseClient = expiredWithARefreshScheduled(answer = granted)

        assertFailsWith<DomainException.NetworkUnavailable> { client.listSnapshots() }
        client.auth.sessionStatus.first { it is SessionStatus.Authenticated && it.session.accessToken == NEW_TOKEN }
        client.listSnapshots()

        assertEquals(setOf<String?>("Bearer $NEW_TOKEN"), bearersSent.toSet())
    }

    @Test
    fun `two refused storage calls send one refresh`() = runTest {
        val client: SupabaseClient = expiredWithARefreshScheduled { awaitCancellation() }

        List(2) { launch { runCatching { client.listSnapshots() } } }.joinAll()
        react()

        assertEquals(1, refreshes.attempts.value)
    }

    @Test
    fun `a storage call refused in the background sends no refresh`() = runTest {
        val client: SupabaseClient = expiredWithARefreshScheduled(answer = granted)
        isInForeground.value = false
        react()

        runCatching { client.listSnapshots() }
        react()

        assertEquals(0, refreshes.attempts.value)
    }

    @Test
    fun `a storage call refused in the background leaves the account signed in`() = runTest {
        val client: SupabaseClient = expiredWithARefreshScheduled(answer = granted)
        isInForeground.value = false
        react()

        runCatching { client.listSnapshots() }
        react()

        assertEquals(OWNER_ID, client.auth.currentUserOrNull()?.id)
    }

    @Test
    fun `leaving while the session is loaded again sends no refresh`() = runTest {
        val refreshesByLoad: List<Int> = LOADS_OF_A_REFUSED_CALL.map { load ->
            isInForeground.value = true
            val before: Int = refreshes.attempts.value
            duringLoad(load) { isInForeground.value = false }
            refreshes.attempts.value - before
        }

        assertEquals(LOADS_OF_A_REFUSED_CALL.map { 0 }, refreshesByLoad)
    }

    @Test
    fun `signing out while the session is loaded again leaves nobody signed in`() = runTest {
        val usersByLoad: List<String?> = LOADS_OF_A_REFUSED_CALL.map { load ->
            duringLoad(load) { DefaultAuthRepository(it).signOut() }.auth.currentUserOrNull()?.id
        }

        assertEquals(LOADS_OF_A_REFUSED_CALL.map { null }, usersByLoad)
    }

    @Test
    fun `switching accounts while the session is loaded again keeps the new account`() = runTest {
        val usersByLoad: List<String?> = LOADS_OF_A_REFUSED_CALL.map { load ->
            duringLoad(load) { DefaultAuthRepository(it).switchAccount() }.auth.currentUserOrNull()?.id
        }

        assertEquals(LOADS_OF_A_REFUSED_CALL.map { OTHER_ID }, usersByLoad)
    }

    @Test
    fun `switching accounts while the session is loaded again keeps the new refresh scheduled`() = runTest(
        timeout = HANG_BOUND,
    ) {
        LOADS_OF_A_REFUSED_CALL.forEach { load ->
            duringLoad(load, settled = { it.awaitScheduledRefresh() }) { DefaultAuthRepository(it).switchAccount() }
        }
    }

    private suspend fun AuthRepository.switchAccount() {
        signOut()
        signIn("other@example.com", "password")
    }

    private suspend fun TestScope.duringLoad(
        load: Int,
        settled: suspend (SupabaseClient) -> Unit = {},
        event: suspend (SupabaseClient) -> Unit,
    ): SupabaseClient {
        val sessions = PausableSessionManager()
        val client: SupabaseClient = expiredWithARefreshScheduled(sessions, granted)
        val pause: PausableSessionManager.Pause = sessions.pauseAtLoad(load)
        runCatching { client.listSnapshots() }
        pause.reached.await()
        react()
        event(client)
        react()
        pause.end.complete(Unit)
        react()
        settled(client)
        following.cancelAndJoin()
        return client
    }

    private suspend fun TestScope.expiredWithARefreshScheduled(
        sessions: SessionManager = MemorySessionManager(),
        answer: RefreshAnswer,
    ): SupabaseClient {
        val client: SupabaseClient = client(sessions, answer)
        sessions.saveSession(session(expiresAt = Clock.System.now() + 1.hours))
        following = backgroundScope.launch { SessionAutoRefresh(client.auth, Clock.System).follow(isInForeground) }
        isInForeground.subscriptionCount.first { it == 1 }
        val expired: UserSession = session(expiresAt = Clock.System.now() - 1.hours)
        sessions.saveSession(expired)
        client.auth.setSessionStatus(SessionStatus.Authenticated(expired))
        return client
    }

    private suspend fun SupabaseClient.awaitScheduledRefresh(): Unit = withContext(Dispatchers.Default) {
        while (!auth.isAutoRefreshRunning) delay(1.milliseconds)
    }

    private suspend fun react(): Unit = withContext(Dispatchers.Default) { delay(REACTION_TIME) }

    private suspend fun SupabaseClient.listSnapshots() {
        SupabaseBackupObjectStore(this).list(prefix = "$OWNER_ID/", limit = 10, offset = 0)
    }

    private fun client(sessions: SessionManager, answer: RefreshAnswer): SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://project.supabase.co",
        supabaseKey = "test-anon-key",
    ) {
        httpEngine = MockEngine { request ->
            if (request.isRefresh()) refreshes.reply(this, answer) else accept(request)
        }
        httpConfig { install(keepSessionOnRefusedRefresh(Clock.System)) }
        install(Auth) {
            sessionManager = sessions
            codeVerifierCache = MemoryCodeVerifierCache()
            autoLoadFromStorage = false
            autoSetupPlatform = false
        }
        install(Storage) {
            requireValidSession = true
            resumable { cache = MemoryResumableCache() }
        }
    }.also { clients += it }

    private fun MockRequestHandleScope.accept(request: HttpRequestData): HttpResponseData {
        if (request.url.encodedPath.endsWith("/token")) return respond(sessionJson(OTHER_ID), headers = JSON)
        bearersSent += request.headers[HttpHeaders.Authorization]
        return respond("[]", headers = JSON)
    }

    private class PausableSessionManager(private val stored: SessionManager = MemorySessionManager()) :
        SessionManager by stored {

        private val loadsUntilPause: AtomicInteger = AtomicInteger(0)

        @Volatile
        private var pause = Pause()

        fun pauseAtLoad(load: Int): Pause = Pause().also {
            pause = it
            loadsUntilPause.set(load)
        }

        override suspend fun loadSession(): UserSession {
            val loaded: Result<UserSession> = runCatching { stored.loadSession() }
            if (loadsUntilPause.getAndDecrement() == 1) {
                pause.reached.complete(Unit)
                pause.end.await()
            }
            return loaded.getOrThrow()
        }

        class Pause {
            val reached: CompletableDeferred<Unit> = CompletableDeferred()
            val end: CompletableDeferred<Unit> = CompletableDeferred()
        }
    }

    private companion object {

        const val OWNER_ID: String = "user-1"
        const val OTHER_ID: String = "user-2"
        const val NEW_TOKEN: String = "new-access-token"

        val LOADS_OF_A_REFUSED_CALL: IntRange = 1..4
        val REACTION_TIME: Duration = 50.milliseconds
        val JSON: Headers = headersOf(HttpHeaders.ContentType, "application/json")

        fun session(expiresAt: Instant): UserSession = UserSession(
            accessToken = "access-token",
            refreshToken = "refresh-token",
            expiresIn = 3600L,
            tokenType = "bearer",
            user = UserInfo(id = OWNER_ID, aud = "authenticated", email = "user@example.com"),
            expiresAt = expiresAt,
        )

        fun sessionJson(userId: String): String =
            """{"access_token":"$NEW_TOKEN","refresh_token":"next-refresh-token","expires_in":3600,""" +
                """"token_type":"bearer","user":{"id":"$userId","aud":"authenticated"}}"""
    }
}

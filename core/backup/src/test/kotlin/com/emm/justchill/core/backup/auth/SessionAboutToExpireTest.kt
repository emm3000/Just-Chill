package com.emm.justchill.core.backup.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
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
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@OptIn(SupabaseInternal::class)
class SessionAboutToExpireTest {

    private val refreshes = RefreshEndpoint()
    private val isReachable: MutableStateFlow<Boolean> = MutableStateFlow(false)
    private val clients: MutableList<SupabaseClient> = mutableListOf()

    @After
    fun stopRetrying() {
        clients.forEach { it.auth.authScope.cancel() }
    }

    @Test
    fun `a retry that gets through replaces the old token`() = runTest {
        val auth: Auth = authWithStored(aboutToExpire) { attempt ->
            if (attempt == 1) offline(attempt) else respond(sessionJson(OWNER_ID), headers = JSON_CONTENT)
        }

        auth.sessionStatus.first { it is SessionStatus.Authenticated && it.session.accessToken == NEW_TOKEN }
        assertEquals(NEW_TOKEN, auth.sessionManager.loadSession().accessToken)
    }

    @Test
    fun `signing out leaves no retry to bring the account back`() = runTest {
        val auth: Auth = retrying()

        DefaultAuthRepository(clients.single(), SessionBoundWork()).signOut()
        val signedInUsers: List<String?> = backgroundScope.recordSignedInUsers(auth)
        isReachable.value = true
        outlastSeveralRetries()

        assertEquals(emptyList(), signedInUsers)
    }

    @Test
    fun `deleting the account leaves no retry to bring it back`() = runTest {
        val auth: Auth = retrying()

        DefaultAuthRepository(clients.single(), SessionBoundWork()).deleteAccount()
        val signedInUsers: List<String?> = backgroundScope.recordSignedInUsers(auth)
        isReachable.value = true
        outlastSeveralRetries()

        assertEquals(emptyList(), signedInUsers)
    }

    @Test
    fun `signing in to another account leaves no retry to bring the old one back`() = runTest {
        val auth: Auth = retrying()

        DefaultAuthRepository(clients.single(), SessionBoundWork()).signIn("other@example.com", "password")
        val signedInUsers: List<String?> = backgroundScope.recordSignedInUsers(auth)
        isReachable.value = true
        outlastSeveralRetries()

        assertEquals(listOf<String?>(OTHER_ID), signedInUsers)
    }

    private fun CoroutineScope.recordSignedInUsers(auth: Auth): List<String?> {
        val users: MutableList<String?> = CopyOnWriteArrayList()
        launch(Dispatchers.Unconfined) {
            auth.sessionStatus.filterIsInstance<SessionStatus.Authenticated>().collect { users += it.session.user?.id }
        }
        return users
    }

    private suspend fun retrying(): Auth {
        val auth: Auth = authWithStored(aboutToExpire) { attempt ->
            if (isReachable.value) respond(sessionJson(OWNER_ID), headers = JSON_CONTENT) else offline(attempt)
        }
        refreshes.attempts.first { it >= 2 }
        return auth
    }

    private suspend fun outlastSeveralRetries(): Unit = withContext(Dispatchers.Default) { delay(RETRY_DELAY * 20) }

    private suspend fun authWithStored(session: UserSession, answer: RefreshAnswer): Auth {
        val sessions = MemorySessionManager()
        sessions.saveSession(session)
        val client: SupabaseClient = sessionClient(
            sessions = sessions,
            retryDelay = RETRY_DELAY,
            installOthers = { install(Postgrest) },
        ) { request ->
            if (request.isRefresh()) refreshes.reply(this, answer) else accept(request)
        }
        clients += client
        return client.auth
    }

    private fun MockRequestHandleScope.accept(request: HttpRequestData): HttpResponseData {
        val body: String = if (request.url.encodedPath.endsWith("/token")) sessionJson(OTHER_ID) else "{}"
        return respond(body, headers = JSON_CONTENT)
    }

    private companion object {

        val RETRY_DELAY: Duration = 10.milliseconds

        val offline: RefreshAnswer = { throw IOException("network is unreachable") }

        val aboutToExpire: UserSession = session(expiresAt = Clock.System.now() + 5.minutes)
    }
}

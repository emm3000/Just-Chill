package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.backup.SupabaseBackupObjectStore
import com.emm.justchill.core.domain.auth.SignOutResult
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.resumable.MemoryResumableCache
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(SupabaseInternal::class, SupabaseExperimental::class)
class ExpiredDuringRefreshTest {

    private val firstAnswer: CompletableDeferred<Unit> = CompletableDeferred()
    private val refreshes = RefreshEndpoint()
    private val clock = MovableClock(Clock.System.now() - 1.hours)
    private val bearersSent: MutableList<String?> = CopyOnWriteArrayList()
    private val client: SupabaseClient = productionLikeClient()

    @After
    fun stopRetrying(): Unit = client.auth.authScope.cancel()

    @Test
    fun `a storage call in an open app sends no refresh beside the one that hangs`() = runTest {
        expireDuringTheRefreshOf(refreshedWhileOpen())

        val _: Result<Unit> = runCatching { listSnapshots() }
        awaitAnyOtherRefresh()

        assertEquals(1, refreshes.attempts.value)
    }

    @Test
    fun `a storage call after a cold start sends no refresh beside the one that hangs`() = runTest {
        expireDuringTheRefreshOf(refreshedOnColdStart())

        val _: Result<Unit> = runCatching { listSnapshots() }
        awaitAnyOtherRefresh()

        assertEquals(1, refreshes.attempts.value)
    }

    @Test
    fun `a storage call with an expired token is a network failure, not a request to sign in`() = runTest {
        expireDuringTheRefreshOf(refreshedOnColdStart())

        assertFailsWith<DomainException.NetworkUnavailable> { listSnapshots() }
    }

    @Test
    fun `a storage call never leaves with an expired token`() = runTest {
        expireDuringTheRefreshOf(refreshedOnColdStart())

        val _: Result<Unit> = runCatching { listSnapshots() }

        assertEquals(emptyList(), bearersSent)
    }

    @Test
    fun `a storage call between two retries leaves the refresh to the next retry`() = runTest {
        firstAnswer.completeExceptionally(IOException("network is unreachable"))
        expireDuringTheRefreshOf(refreshedWhileOpen())

        val _: Result<Unit> = runCatching { listSnapshots() }
        awaitAnyOtherRefresh()

        assertEquals(1, refreshes.attempts.value)
    }

    @Test
    fun `a storage call after the refresh goes out with the new token`() = runTest {
        expireDuringTheRefreshOf(refreshedOnColdStart())
        val _: Result<Unit> = runCatching { listSnapshots() }

        firstAnswer.complete(Unit)
        client.auth.sessionStatus.first { it is SessionStatus.Authenticated && it.session.accessToken == NEW_TOKEN }
        listSnapshots()

        assertEquals(setOf<String?>("Bearer $NEW_TOKEN"), bearersSent.toSet())
    }

    @Test
    fun `deleting the account with an expired token is a network failure, not a request to sign in`() = runTest {
        expireDuringTheRefreshOf(refreshedOnColdStart())

        assertFailsWith<DomainException.NetworkUnavailable> { DefaultAuthRepository(client).deleteAccount() }
    }

    @Test
    fun `deleting the account sends no refresh beside the one that hangs`() = runTest {
        expireDuringTheRefreshOf(refreshedOnColdStart())

        val _: Result<Unit> = runCatching { DefaultAuthRepository(client).deleteAccount() }
        awaitAnyOtherRefresh()

        assertEquals(1, refreshes.attempts.value)
    }

    @Test
    fun `signing out sends no refresh beside the one that hangs`() = runTest {
        expireDuringTheRefreshOf(refreshedOnColdStart())

        DefaultAuthRepository(client).signOut()
        awaitAnyOtherRefresh()

        assertEquals(1, refreshes.attempts.value)
    }

    @Test
    fun `signing out with an expired token does not claim the server revoked it`() = runTest {
        expireDuringTheRefreshOf(refreshedOnColdStart())

        assertEquals(SignOutResult.LocalOnly, DefaultAuthRepository(client).signOut())
    }

    @Test
    fun `signing out leaves no refresh to bring the account back`() = runTest {
        expireDuringTheRefreshOf(refreshedOnColdStart())
        val tokensSignedIn: List<String> = backgroundScope.recordTokensSignedIn()

        DefaultAuthRepository(client).signOut()
        firstAnswer.complete(Unit)
        awaitSessionJobs()

        assertEquals(listOf(OLD_TOKEN), tokensSignedIn)
    }

    private suspend fun listSnapshots() {
        SupabaseBackupObjectStore(client).list(prefix = "user-1/", limit = 10, offset = 0)
    }

    private suspend fun TestScope.expireDuringTheRefreshOf(stored: UserSession) {
        client.auth.sessionManager.saveSession(stored)
        backgroundScope.launch { SessionAutoRefresh(client.auth, clock).follow(MutableStateFlow(true)) }
        refreshes.attempts.first { it == 1 }
        client.auth.awaitInitialization()
        withContext(Dispatchers.Default) { delay(stored.expiresAt - Clock.System.now()) }
        clock.moveBy(2.hours)
    }

    private suspend fun awaitAnyOtherRefresh(): Unit = withContext(Dispatchers.Default) { delay(REACTION_TIME) }

    private suspend fun awaitSessionJobs() {
        withContext(Dispatchers.Default) {
            withTimeoutOrNull(1.seconds) { client.auth.authScope.coroutineContext.job.children.toList().joinAll() }
        }
    }

    private fun CoroutineScope.recordTokensSignedIn(): List<String> {
        val tokens: MutableList<String> = CopyOnWriteArrayList()
        launch(Dispatchers.Unconfined) {
            client.auth.sessionStatus.filterIsInstance<SessionStatus.Authenticated>()
                .collect { tokens += it.session.accessToken }
        }
        return tokens
    }

    private fun productionLikeClient(): SupabaseClient = sessionClient(
        installOthers = {
            install(Postgrest) { requireValidSession = true }
            install(Storage) {
                requireValidSession = true
                resumable { cache = MemoryResumableCache() }
            }
        },
    ) { request ->
        if (request.isRefresh()) refreshes.reply(this) { answerTheFirst(it) } else accept(request)
    }

    private suspend fun MockRequestHandleScope.answerTheFirst(attempt: Int): HttpResponseData {
        if (attempt > 1) throw IOException("network is unreachable")
        firstAnswer.await()
        return respond(sessionJson(OWNER_ID), headers = JSON_CONTENT)
    }

    private fun MockRequestHandleScope.accept(request: HttpRequestData): HttpResponseData {
        bearersSent += request.headers[HttpHeaders.Authorization]
        return respond("[]", headers = JSON_CONTENT)
    }

    private companion object {

        val REACTION_TIME: Duration = 50.milliseconds

        fun refreshedOnColdStart(): UserSession = session(expiresAt = Clock.System.now())

        fun refreshedWhileOpen(): UserSession =
            session(expiresAt = Clock.System.now() + 500.milliseconds, lifetime = 1.seconds)
    }
}

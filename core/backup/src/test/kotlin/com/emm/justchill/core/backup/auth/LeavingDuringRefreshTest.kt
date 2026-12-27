package com.emm.justchill.core.backup.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@OptIn(SupabaseInternal::class)
class LeavingDuringRefreshTest {

    private val refreshes = RefreshEndpoint()
    private val isInFront: MutableStateFlow<Boolean> = MutableStateFlow(true)
    private val edgesAsTheLifecycleReplaysThem: Flow<Boolean> = isInFront.dropWhile { !it }
    private val firstAnswer: CompletableDeferred<Unit> = CompletableDeferred()
    private val clients: MutableList<SupabaseClient> = CopyOnWriteArrayList()

    @After
    fun stopRetrying(): Unit = clients.forEach { it.auth.authScope.cancel() }

    @Test
    fun `leaving during the first refresh stops the retries with no network`() = runTest(timeout = HANG_BOUND) {
        assertEquals(1, attemptsWhenLeavingDuringTheFirst(offline))
    }

    @Test
    fun `leaving during the first refresh stops the retries of a refused refresh`() = runTest(timeout = HANG_BOUND) {
        assertEquals(1, attemptsWhenLeavingDuringTheFirst(refused))
    }

    @Test
    fun `leaving during the first refresh leaves no refresh running`() = runTest(timeout = HANG_BOUND) {
        attemptsWhenLeavingDuringTheFirst(offline)

        assertFalse(clients.single().auth.isAutoRefreshRunning)
    }

    @Test
    fun `leaving during the first refresh keeps the session stored`() = runTest(timeout = HANG_BOUND) {
        attemptsWhenLeavingDuringTheFirst(refused)

        assertEquals(OWNER_ID, clients.single().storedUserId())
    }

    @Test
    fun `coming back after leaving during the first refresh resumes the retries one at a time`() = runTest(
        timeout = HANG_BOUND,
    ) {
        attemptsWhenLeavingDuringTheFirst(offline)
        val attemptsAway: Int = refreshes.attempts.value

        isInFront.value = true
        refreshes.attempts.first { it >= attemptsAway + 3 }

        assertEquals(1, refreshes.mostInFlight.value)
    }

    @Test
    fun `an instant leave and return waits for the cancelled refresh to end`() = runTest(timeout = HANG_BOUND) {
        opened(session(expiresAt = Clock.System.now() - 1.hours)) { attempt ->
            if (attempt == 1) offline(attempt)
            try {
                awaitCancellation()
            } finally {
                withContext(NonCancellable) { delay(SLOW_UNWINDING) }
            }
        }
        refreshes.attempts.first { it == 2 }

        isInFront.value = false
        react()
        isInFront.value = true
        refreshes.attempts.first { it == 3 }
        outlastSeveralRetries()

        assertEquals(1, refreshes.mostInFlight.value)
        assertEquals(3, refreshes.attempts.value)
    }

    @Test
    fun `a refresh that starts in the background is never sent`() = runTest(timeout = HANG_BOUND) {
        attemptsWhenLeavingDuringTheFirst(offline)

        clients.single().auth.loadFromStorage()
        outlastSeveralRetries()

        assertEquals(1, refreshes.attempts.value)
    }

    @Test
    fun `a refresh scheduled in the background is scheduled again on return`() = runTest(timeout = HANG_BOUND) {
        val sessions = MemorySessionManager()
        val client: SupabaseClient = opened(session(expiresAt = Clock.System.now() + 1.hours), sessions, offline)
        isInFront.value = false
        react()
        client.auth.importSession(session(expiresAt = Clock.System.now() + 1.hours))

        sessions.saveSession(session(expiresAt = Clock.System.now() + 5.minutes))
        isInFront.value = true

        refreshes.attempts.first { it >= 1 }
    }

    @Test
    fun `leaving while the stored session is still being read stops the scheduled refresh`() = runTest(
        timeout = HANG_BOUND,
    ) {
        val isReadable: MutableStateFlow<Boolean> = MutableStateFlow(true)
        val edges: MutableSharedFlow<Boolean> = MutableSharedFlow()
        val auth: Auth = sessionClient(
            SlowSessionManager(isReadable),
        ) { awaitCancellation() }.also { clients += it }.auth
        auth.sessionManager.saveSession(session(expiresAt = Clock.System.now() + 1.hours))
        backgroundScope.launch { SessionAutoRefresh(auth, Clock.System).follow(edges) }
        react()
        isReadable.value = false
        edges.emit(true)
        react()
        assertTrue(auth.isAutoRefreshRunning)

        edges.emit(false)
        react()

        assertFalse(auth.isAutoRefreshRunning)
        isReadable.value = true
    }

    @Test
    fun `a load that ends after the app left schedules no refresh`() = runTest(timeout = HANG_BOUND) {
        val isReadable: MutableStateFlow<Boolean> = MutableStateFlow(true)
        val sessions = SlowSessionManager(isReadable, blockedFrom = READ_OF_THE_LIBRARY)
        val edges: MutableSharedFlow<Boolean> = MutableSharedFlow()
        val auth: Auth = sessionClient(sessions) { awaitCancellation() }.also { clients += it }.auth
        sessions.saveSession(session(expiresAt = Clock.System.now() + 1.hours))
        isReadable.value = false
        backgroundScope.launch { SessionAutoRefresh(auth, Clock.System).follow(edges) }
        sessions.reads.first { it == READ_OF_THE_LIBRARY }

        backgroundScope.launch { edges.emit(false) }
        react()
        isReadable.value = true
        react()

        assertFalse(auth.isAutoRefreshRunning)
    }

    @Test
    fun `no order of leaves and returns puts two refreshes in flight`() = runTest(timeout = HANG_BOUND) {
        leaveAndReturnManyTimes()

        assertEquals(1, refreshes.mostInFlight.value)
    }

    @Test
    fun `no order of leaves and returns signs the account out`() = runTest(timeout = HANG_BOUND) {
        val signOuts: List<SessionStatus> = leaveAndReturnManyTimes()

        assertEquals(emptyList(), signOuts)
        assertEquals(OWNER_ID, clients.single().storedUserId())
    }

    @Test
    fun `no order of leaves and returns goes on refreshing in the background`() = runTest(timeout = HANG_BOUND) {
        leaveAndReturnManyTimes()
        react()
        val attemptsOnLeaving: Int = refreshes.attempts.value

        outlastSeveralRetries()

        assertEquals(attemptsOnLeaving, refreshes.attempts.value)
    }

    private suspend fun TestScope.leaveAndReturnManyTimes(): List<SessionStatus> {
        val random = Random(ORDERS_SEED)
        val client: SupabaseClient = opened(session(expiresAt = Clock.System.now() - 1.hours)) { attempt ->
            pause(random.nextInt(MOST_MICROSECONDS).microseconds)
            if (attempt % 2 == 0) offline(attempt) else refused(attempt)
        }
        val signOuts: List<SessionStatus> = recordSignOuts(client)

        repeat(EDGES) {
            isInFront.value = !isInFront.value
            pause(random.nextInt(MOST_MICROSECONDS).microseconds)
        }
        isInFront.value = false
        return signOuts
    }

    private suspend fun TestScope.attemptsWhenLeavingDuringTheFirst(answer: RefreshAnswer): Int {
        opened(session(expiresAt = Clock.System.now() - 1.hours)) { attempt ->
            if (attempt == 1) firstAnswer.await()
            answer(attempt)
        }
        refreshes.attempts.first { it == 1 }

        isInFront.value = false
        react()
        firstAnswer.complete(Unit)
        outlastSeveralRetries()
        return refreshes.attempts.value
    }

    private suspend fun TestScope.opened(
        stored: UserSession,
        sessions: SessionManager = MemorySessionManager(),
        answer: RefreshAnswer,
    ): SupabaseClient {
        val client: SupabaseClient = sessionClient(sessions, RETRY_DELAY) { refreshes.reply(this, answer) }
        clients += client
        sessions.saveSession(stored)
        backgroundScope.launch {
            SessionAutoRefresh(client.auth, Clock.System).follow(edgesAsTheLifecycleReplaysThem)
        }
        return client
    }

    private fun TestScope.recordSignOuts(client: SupabaseClient): List<SessionStatus> {
        val signOuts: MutableList<SessionStatus> = CopyOnWriteArrayList()
        backgroundScope.launch(Dispatchers.Unconfined, CoroutineStart.UNDISPATCHED) {
            client.auth.sessionStatus.collect { if (it is SessionStatus.NotAuthenticated) signOuts += it }
        }
        return signOuts
    }

    private suspend fun SupabaseClient.storedUserId(): String? = auth.sessionManager.storedSessionOrNull()?.user?.id

    private suspend fun react(): Unit = pause(REACTION_TIME)

    private suspend fun outlastSeveralRetries(): Unit = pause(RETRY_DELAY * 20)

    private suspend fun pause(duration: Duration): Unit = withContext(Dispatchers.Default) { delay(duration) }

    private class SlowSessionManager(
        private val isReadable: StateFlow<Boolean>,
        private val blockedFrom: Int = 1,
        private val stored: SessionManager = MemorySessionManager(),
    ) : SessionManager by stored {

        val reads: MutableStateFlow<Int> = MutableStateFlow(0)

        override suspend fun loadSession(): UserSession {
            reads.update { it + 1 }
            if (reads.value >= blockedFrom) runBlocking { isReadable.first { it } }
            return stored.loadSession()
        }
    }

    private companion object {

        const val READ_OF_THE_LIBRARY: Int = 3
        const val EDGES: Int = 400
        const val MOST_MICROSECONDS: Int = 3_000
        const val ORDERS_SEED: Int = 795

        val RETRY_DELAY: Duration = 10.milliseconds
        val REACTION_TIME: Duration = 50.milliseconds
        val SLOW_UNWINDING: Duration = 200.milliseconds

        val offline: RefreshAnswer = { throw IOException("network is unreachable") }
        val refused: RefreshAnswer = { respond("{}", HttpStatusCode.TooManyRequests, JSON_CONTENT) }
    }
}

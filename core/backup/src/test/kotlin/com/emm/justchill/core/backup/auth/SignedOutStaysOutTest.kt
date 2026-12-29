package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.backup.SupabaseBackupObjectStore
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.resumable.MemoryResumableCache
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@OptIn(SupabaseInternal::class, SupabaseExperimental::class)
class SignedOutStaysOutTest {

    private val sessions = HeldSessionManager()
    private val sessionBoundWork = SessionBoundWork()
    private val clients: MutableList<SupabaseClient> = CopyOnWriteArrayList()
    private val bearersSent: MutableList<String?> = CopyOnWriteArrayList()
    private val logoutStarted: CompletableDeferred<Unit> = CompletableDeferred()
    private var refreshAnswer: RefreshAnswer = { respond(sessionJson(OWNER_ID), headers = JSON_CONTENT) }
    private var logoutAnswer: RefreshAnswer = { respondOk() }
    private var userSigningIn: String = OTHER_ID
    private var storageStatus: HttpStatusCode = HttpStatusCode.OK
    private var storageCallFailure: Throwable? = null

    @After
    fun stopRefreshing(): Unit = clients.forEach { it.auth.authScope.cancel() }

    @Test
    fun `signing out while a refreshed session is being saved leaves nobody signed in`() = runTest(
        timeout = HANG_BOUND,
    ) {
        assertEquals(NOBODY, whileARefreshIsSaved { signOut() })
    }

    @Test
    fun `deleting the account while a refreshed session is being saved leaves nobody signed in`() = runTest(
        timeout = HANG_BOUND,
    ) {
        assertEquals(NOBODY, whileARefreshIsSaved { deleteAccount() })
    }

    @Test
    fun `switching accounts while a refreshed session is being saved keeps the new account`() = runTest(
        timeout = HANG_BOUND,
    ) {
        assertEquals(Outcome(SIGN_IN_TOKEN), whileARefreshIsSaved { switchAccount() })
    }

    @Test
    fun `signing in again as the same account while a refreshed session is being saved keeps the new session`() =
        runTest(timeout = HANG_BOUND) {
            userSigningIn = OWNER_ID

            assertEquals(Outcome(SIGN_IN_TOKEN), whileARefreshIsSaved { switchAccount() })
        }

    @Test
    fun `signing out while a load saves the session leaves nobody signed in`() = runTest(timeout = HANG_BOUND) {
        assertEquals(NOBODY, whileALoadIsSaved { signOut() })
    }

    @Test
    fun `switching accounts while a load saves the session keeps the new account`() = runTest(timeout = HANG_BOUND) {
        assertEquals(Outcome(SIGN_IN_TOKEN), whileALoadIsSaved { switchAccount() })
    }

    @Test
    fun `signing out while a storage call refreshes the session leaves nobody signed in`() = runTest(
        timeout = HANG_BOUND,
    ) {
        assertEquals(NOBODY, whileAStorageCallRefreshes { signOut() })
    }

    @Test
    fun `deleting the account while a storage call refreshes the session leaves nobody signed in`() = runTest(
        timeout = HANG_BOUND,
    ) {
        assertEquals(NOBODY, whileAStorageCallRefreshes { deleteAccount() })
    }

    @Test
    fun `switching accounts while a storage call refreshes the session keeps the new account`() = runTest(
        timeout = HANG_BOUND,
    ) {
        assertEquals(Outcome(SIGN_IN_TOKEN), whileAStorageCallRefreshes { switchAccount() })
    }

    @Test
    fun `a storage call cut by a sign-out ends as unauthorized, not as cancelled`() = runTest(timeout = HANG_BOUND) {
        whileAStorageCallRefreshes { signOut() }

        assertIs<DomainException.Unauthorized>(storageCallFailure)
    }

    @Test
    fun `a storage call that starts right before the session ends is cut too`() = runTest(timeout = HANG_BOUND) {
        val busyScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val auth: Auth = sessionClient(authScope = busyScope) { respondOk() }.also { clients += it }.settled().auth
        val call: Deferred<Throwable?> = async(start = CoroutineStart.UNDISPATCHED) {
            runCatching { auth.untilSessionIsForgotten { awaitCancellation() } }.exceptionOrNull()
        }

        auth.forgetSession()
        val failure: Throwable? = withContext(Dispatchers.Default) {
            withTimeoutOrNull(TIME_TO_FINISH_WITHOUT_WAITING) { call.await() }
        }
        call.cancel()

        assertIs<DomainException.Unauthorized>(failure)
    }

    @Test
    fun `a storage call that fails on its own keeps its error and leaves the refresh scheduled`() = runTest(
        timeout = HANG_BOUND,
    ) {
        storageStatus = HttpStatusCode.InternalServerError
        val client: SupabaseClient = opened(session(expiresAt = Clock.System.now() + 1.hours))
        client.awaitScheduledRefresh()

        assertFailsWith<RestException> { client.listSnapshotsOf(OWNER_ID) }

        assertEquals(true, client.auth.isAutoRefreshRunning)
    }

    @Test
    fun `a storage call after signing out never carries the old account`() = runTest(timeout = HANG_BOUND) {
        whileARefreshIsSaved { signOut() }

        val _: Result<Unit> = runCatching { clients.first().listSnapshotsOf(OWNER_ID) }

        assertEquals(emptyList(), bearersSent)
    }

    @Test
    fun `a storage call after switching accounts carries only the new account`() = runTest(timeout = HANG_BOUND) {
        whileARefreshIsSaved { switchAccount() }

        clients.first().listSnapshotsOf(OTHER_ID)

        assertEquals(listOf<String?>("Bearer $SIGN_IN_TOKEN"), bearersSent)
    }

    @Test
    fun `a refresh with no sign-out in between is saved`() = runTest(timeout = HANG_BOUND) {
        assertEquals(Outcome(NEW_TOKEN).copy(shown = setOf(OLD_TOKEN, NEW_TOKEN)), whileARefreshIsSaved { })
    }

    @Test
    fun `a sign-out that is cancelled leaves the refresh scheduled`() = runTest(timeout = HANG_BOUND) {
        logoutAnswer = {
            logoutStarted.complete(Unit)
            awaitCancellation()
        }
        val client: SupabaseClient = opened(session(expiresAt = Clock.System.now() + 1.hours))
        client.awaitScheduledRefresh()

        val signingOut: Job = launch { DefaultAuthRepository(client, sessionBoundWork).signOut() }
        logoutStarted.await()
        signingOut.cancelAndJoin()

        client.awaitScheduledRefresh()
        assertEquals(OLD_TOKEN, client.auth.currentAccessTokenOrNull())
    }

    @Test
    fun `no work on the session starts while a sign-out is under way`() = runTest(timeout = HANG_BOUND) {
        logoutAnswer = {
            logoutStarted.complete(Unit)
            awaitCancellation()
        }
        val client: SupabaseClient = opened(session(expiresAt = Clock.System.now() + 1.hours))
        client.awaitScheduledRefresh()
        val signingOut: Job = launch { DefaultAuthRepository(client, sessionBoundWork).signOut() }
        logoutStarted.await()

        val ran: MutableList<String> = mutableListOf()
        sessionBoundWork.runWithin(sessionBoundWork.sessionNumber) { ran += "during the sign-out" }
        signingOut.cancelAndJoin()
        sessionBoundWork.runWithin(sessionBoundWork.sessionNumber) { ran += "after it was cancelled" }

        assertEquals(listOf("after it was cancelled"), ran)
    }

    @Test
    fun `a revoked session reported while signing out does not sign out the next account`() = runTest(
        timeout = HANG_BOUND,
    ) {
        logoutAnswer = { respond(SESSION_NOT_FOUND, HttpStatusCode.Forbidden, JSON_CONTENT) }
        val client: SupabaseClient = opened(session(expiresAt = Clock.System.now() + 1.hours))
        client.awaitScheduledRefresh()
        val held: HeldCall = sessions.holdNextDelete()

        val outcome: Outcome = client.outcomeOf(held) { switchAccount() }

        assertEquals(Outcome(SIGN_IN_TOKEN), outcome)
    }

    private suspend fun whileARefreshIsSaved(event: suspend AuthRepository.() -> Unit): Outcome {
        val held: HeldCall = sessions.holdSaveOf(NEW_TOKEN)
        val aboutToExpire: UserSession = session(expiresAt = Clock.System.now() + 5.minutes)
        val client: SupabaseClient = opened(aboutToExpire)
        held.caller.await()
        client.auth.setSessionStatus(SessionStatus.Authenticated(aboutToExpire))
        return client.outcomeOf(held, event)
    }

    private suspend fun whileAStorageCallRefreshes(event: suspend AuthRepository.() -> Unit): Outcome {
        val client: SupabaseClient = opened(session(expiresAt = Clock.System.now() + 1.hours))
        client.awaitScheduledRefresh()
        val expired: UserSession = session(expiresAt = Clock.System.now() - 1.hours)
        sessions.seed(expired)
        client.auth.setSessionStatus(SessionStatus.Authenticated(expired))
        val held: HeldCall = sessions.holdSaveOf(NEW_TOKEN)
        return withContext(Dispatchers.Default) {
            val storageCall: Job = launch {
                storageCallFailure = runCatching { client.listSnapshotsOf(OWNER_ID) }.exceptionOrNull()
            }
            client.outcomeOf(held, event).also { storageCall.join() }
        }
    }

    private suspend fun SupabaseClient.listSnapshotsOf(userId: String) {
        SupabaseBackupObjectStore(this).list(prefix = "$userId/", limit = 1, offset = 0)
    }

    private suspend fun whileALoadIsSaved(event: suspend AuthRepository.() -> Unit): Outcome {
        val held: HeldCall = sessions.holdSaveOf(OLD_TOKEN)
        return opened(session(expiresAt = Clock.System.now() + 1.hours)).outcomeOf(held, event)
    }

    private suspend fun SupabaseClient.outcomeOf(held: HeldCall, event: suspend AuthRepository.() -> Unit): Outcome =
        withContext(Dispatchers.Default) {
            if (!held.isReachedByTheEvent) held.caller.await()
            val running: Job = launch(CALLED_BY_THE_EVENT, CoroutineStart.UNDISPATCHED) {
                DefaultAuthRepository(this@outcomeOf, sessionBoundWork).event()
            }
            withTimeoutOrNull(TIME_TO_FINISH_WITHOUT_WAITING) { running.join() }
            val caller: Job? = withTimeoutOrNull(TIME_TO_FINISH_WITHOUT_WAITING) { held.caller.await() }
            val shownAfterTheEvent: MutableList<String?> = CopyOnWriteArrayList()
            val hasShownAStatus: CompletableDeferred<Unit> = CompletableDeferred()
            val recording: Job = launch(Dispatchers.Unconfined, CoroutineStart.UNDISPATCHED) {
                running.join()
                auth.sessionStatus.collect {
                    shownAfterTheEvent += it.tokenShown()
                    hasShownAStatus.complete(Unit)
                }
            }
            if (running.isCompleted) hasShownAStatus.await()
            held.end.complete(Unit)
            running.join()
            caller?.join()
            val stored: String? = sessions.storedSessionOrNull()?.accessToken
            val isRefreshing: Boolean = auth.isAutoRefreshRunning
            hasShownAStatus.await()
            recording.cancelAndJoin()
            Outcome(shownAfterTheEvent.toSet(), stored, tokenAfterRestart(), isRefreshing)
        }

    private fun SessionStatus.tokenShown(): String? = (this as? SessionStatus.Authenticated)?.session?.accessToken

    private suspend fun tokenAfterRestart(): String? = client().settled().auth.currentAccessTokenOrNull()

    private suspend fun opened(stored: UserSession): SupabaseClient {
        sessions.seed(stored)
        return client()
    }

    private suspend fun SupabaseClient.awaitScheduledRefresh(): Unit = withContext(Dispatchers.Default) {
        while (!auth.isAutoRefreshRunning) delay(1.milliseconds)
    }

    private suspend fun AuthRepository.switchAccount() {
        signOut()
        signIn("other@example.com", "password")
    }

    private fun client(): SupabaseClient = sessionClient(
        sessions = sessions,
        installOthers = {
            install(Postgrest) { requireValidSession = true }
            install(Storage) {
                requireValidSession = true
                resumable { cache = MemoryResumableCache() }
            }
        },
    ) { request -> accept(request) }.also { clients += it }

    private suspend fun MockRequestHandleScope.accept(request: HttpRequestData): HttpResponseData {
        val path: String = request.url.encodedPath
        return when {
            request.isRefresh() -> refreshAnswer(1)

            path.endsWith("/token") -> respond(sessionJson(userSigningIn, SIGN_IN_TOKEN), headers = JSON_CONTENT)

            path.endsWith("/logout") -> logoutAnswer(1)

            path.contains("/storage/") -> {
                bearersSent += request.headers[HttpHeaders.Authorization]
                respond(if (storageStatus.isSuccess()) "[]" else "{}", storageStatus, JSON_CONTENT)
            }

            else -> respondOk()
        }
    }

    private data class Outcome(
        val shown: Set<String?>,
        val stored: String?,
        val afterRestart: String?,
        val isRefreshing: Boolean,
    ) {
        constructor(token: String) : this(setOf(token), token, token, isRefreshing = true)
    }

    private class HeldCall(val isReachedByTheEvent: Boolean) {
        val caller: CompletableDeferred<Job> = CompletableDeferred()
        val end: CompletableDeferred<Unit> = CompletableDeferred()

        suspend fun holdAsAKeystoreCallThatCannotBeCancelled() {
            caller.complete(currentCoroutineContext().job)
            runBlocking { end.await() }
        }
    }

    private class HeldSessionManager(private val stored: SessionManager = MemorySessionManager()) :
        SessionManager by stored {

        @Volatile
        private var tokenHeld: String? = null

        @Volatile
        private var heldSave = HeldCall(isReachedByTheEvent = false)

        @Volatile
        private var heldDelete: HeldCall? = null

        suspend fun seed(session: UserSession): Unit = stored.saveSession(session)

        fun holdSaveOf(accessToken: String): HeldCall = HeldCall(isReachedByTheEvent = false).also {
            heldSave = it
            tokenHeld = accessToken
        }

        fun holdNextDelete(): HeldCall = HeldCall(isReachedByTheEvent = true).also { heldDelete = it }

        override suspend fun saveSession(session: UserSession) {
            if (session.accessToken == tokenHeld) {
                tokenHeld = null
                heldSave.holdAsAKeystoreCallThatCannotBeCancelled()
            }
            stored.saveSession(session)
        }

        override suspend fun deleteSession() {
            val held: HeldCall? = heldDelete.takeIf { currentCoroutineContext()[CoroutineName] != CALLED_BY_THE_EVENT }
            if (held != null) {
                heldDelete = null
                held.holdAsAKeystoreCallThatCannotBeCancelled()
            }
            stored.deleteSession()
        }
    }

    private companion object {

        val CALLED_BY_THE_EVENT = CoroutineName("the sign-out, deletion or switch under test")

        const val SIGN_IN_TOKEN: String = "sign-in-token"
        const val SESSION_NOT_FOUND: String =
            """{"code":403,"error_code":"session_not_found","msg":"Session from session_id claim does not exist"}"""

        val NOBODY = Outcome(shown = setOf(null), stored = null, afterRestart = null, isRefreshing = false)
        val TIME_TO_FINISH_WITHOUT_WAITING: Duration = 500.milliseconds
    }
}

package com.emm.justchill.core.backup

import android.content.Context
import android.os.Looper
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ProcessLifecycleOwner
import com.emm.justchill.core.SupabaseConfig
import com.emm.justchill.core.backup.auth.DefaultAuthRepository
import com.emm.justchill.core.backup.auth.sessionBoundWork
import com.emm.justchill.core.di.provideSupabaseClient
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupPruneReport
import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.cloud.UndecidedCopies
import com.emm.justchill.core.lifecycle.backgroundEvents
import com.emm.justchill.core.lifecycle.resumeEvents
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.NoOpDiagnosticsLogger
import com.emm.justchill.core.testing.touchedLedgerCheck
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.SettingsInitializer
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.SessionRequiredException
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.storage.storage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkObject
import io.mockk.unmockkStatic
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainCoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.coroutines.CoroutineContext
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
import com.emm.justchill.core.domain.auth.SessionStatus as DomainSessionStatus

@OptIn(ExperimentalCoroutinesApi::class, SupabaseInternal::class)
class BackgroundBackupTest {

    private val mainThread = AndroidLikeMain()
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val process = FakeProcess()
    private val sessions = MemorySessionManager()
    private val server = FakeSupabase()
    private val copyDecisions = DefaultCopyDecisionStore(MapSettings())
    private val copyOwnership = DefaultCopyOwnershipStore(MapSettings())
    private val metadata = RecordingBackupMetadataStore(DefaultBackupMetadataStore(MapSettings()))
    private val exportEnd: CompletableDeferred<Unit> = CompletableDeferred()
    private val client: SupabaseClient by lazy {
        provideSupabaseClient(
            config = SupabaseConfig(url = "https://project.supabase.co", anonKey = "test-anon-key"),
            sessions = sessions,
            clock = Clock.System,
            engine = MockEngine { request -> with(server) { answer(request) } },
        )
    }

    @Before
    fun setUp() {
        val mainLooper: Looper = mockk { every { thread } returns mainThread.thread }
        mockkStatic(Looper::class)
        mockkObject(ProcessLifecycleOwner)
        every { ProcessLifecycleOwner.get() } returns process
        every { Looper.getMainLooper() } returns mainLooper
        Dispatchers.setMain(mainThread)
        SettingsInitializer().create(mockk<Context>(relaxed = true))
        metadata.setDestinationDisclosed(USER_ID, DISCLOSED_AT)
    }

    @After
    fun tearDown() {
        exportEnd.complete(Unit)
        runBlocking {
            scope.coroutineContext.job.cancelAndJoin()
            client.auth.authScope.coroutineContext.job.cancelAndJoin()
        }
        Dispatchers.resetMain()
        mainThread.close()
        unmockkObject(ProcessLifecycleOwner)
        unmockkStatic(Looper::class)
    }

    @Test
    fun `leaving the app uploads the snapshot while the app stays in the background`() = runBlocking {
        openApp(FakeSnapshotLedger())

        moveAppTo(Lifecycle.Event.ON_STOP)

        assertEquals(CycleEnd.Uploaded, metadata.awaitCycleEnd())
        assertEquals(setOf("$SNAPSHOT_KEY.manifest.json", SNAPSHOT_KEY), server.objects.keys.toSet())
    }

    @Test
    fun `a sign-out while the snapshot is being written uploads nothing`() = runBlocking {
        openApp(FakeSnapshotLedger(onExport = { client.auth.clearSession() }))

        moveAppTo(Lifecycle.Event.ON_STOP)

        assertEquals(CycleEnd.Failed(BackupFailureReason.Unauthorized), metadata.awaitCycleEnd())
        assertEquals(emptySet(), server.objects.keys.toSet())
    }

    @Test
    fun `leaving the app stops the token refresh`() = runBlocking {
        openApp(FakeSnapshotLedger())

        moveAppTo(Lifecycle.Event.ON_STOP)

        awaitNoRefreshRunning()
    }

    @Test
    fun `an expired session is refreshed when the app comes back`() = runBlocking {
        signInWithNoUploadToRefreshTheToken()
        moveAppTo(Lifecycle.Event.ON_START)
        moveAppTo(Lifecycle.Event.ON_STOP)
        expireSession()

        moveAppTo(Lifecycle.Event.ON_START)

        assertEquals(
            REFRESHED_TOKEN,
            awaitStatus<SessionStatus.Authenticated> { !it.session.isExpired() }.session.accessToken,
        )
    }

    @Test
    fun `an expired session stops reading as signed in before the return can start a backup`() = runBlocking {
        openApp(FakeSnapshotLedger())
        moveAppTo(Lifecycle.Event.ON_STOP)
        expireSession()
        server.refreshGate = CompletableDeferred()

        val statusOnReturn: SessionStatus = withContext(Dispatchers.Main) {
            process.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_START)
            client.auth.sessionStatus.value
        }

        assertEquals(SessionStatus.Initializing, statusOnReturn)
    }

    @Test
    fun `an offline return with an expired session never asks to sign in again`() = runBlocking {
        val ledger = FakeSnapshotLedger()
        val orchestrator: BackupOrchestrator = openApp(ledger)
        server.isReachable = false
        moveAppTo(Lifecycle.Event.ON_STOP)
        assertEquals(CycleEnd.Failed(BackupFailureReason.Network), metadata.awaitCycleEnd())
        expireSession()

        returnWhileTheMainThreadIsBusy(untilStarted = ledger.exports)
        awaitStatus<SessionStatus.RefreshFailure>()
        orchestrator.awaitQueuedCycles()

        assertEquals(setOf(BackupFailureReason.Network), metadata.failures.toSet())
    }

    @Test
    fun `a session that expired before the app was first opened never reads as signed out`() = runBlocking {
        signInWithNoUploadToRefreshTheToken()
        expireSession()
        server.refreshGate = CompletableDeferred()
        val statuses: MutableList<SessionStatus> = CopyOnWriteArrayList()
        val recording: Job = scope.launch(
            Dispatchers.Unconfined,
        ) { client.auth.sessionStatus.collect { statuses += it } }

        moveAppTo(Lifecycle.Event.ON_START)
        delay(REFRESH_DURATION)
        server.refreshGate.complete(Unit)
        awaitStatus<SessionStatus.Authenticated> { !it.session.isExpired() }
        recording.cancel()

        assertEquals(emptyList(), statuses.filterIsInstance<SessionStatus.NotAuthenticated>())
    }

    @Test
    fun `a refresh refused by the rate limit leaves the account signed in`() = runBlocking {
        server.refreshRefusal = RefreshRefusal(HttpStatusCode.TooManyRequests, RATE_LIMITED)

        openAppWithExpiredSession()

        assertEquals(DomainSessionStatus.Authenticated(ACCOUNT), settledAccountStatus())
    }

    @Test
    fun `the return after a rate limited refresh refreshes the session`() = runBlocking {
        server.refreshRefusal = RefreshRefusal(HttpStatusCode.TooManyRequests, RATE_LIMITED)
        openAppWithExpiredSession()
        awaitStatus<SessionStatus.RefreshFailure>()
        server.refreshRefusal = null

        moveAppTo(Lifecycle.Event.ON_STOP)
        moveAppTo(Lifecycle.Event.ON_START)

        assertEquals(REFRESHED_TOKEN, awaitStatus<SessionStatus.Authenticated>().session.accessToken)
    }

    @Test
    fun `a refresh token the server no longer knows signs the account out`() = runBlocking {
        server.refreshRefusal = RefreshRefusal(HttpStatusCode.BadRequest, REFRESH_TOKEN_NOT_FOUND)

        openAppWithExpiredSession()

        assertEquals(DomainSessionStatus.NotAuthenticated, settledAccountStatus())
    }

    @Test
    fun `an offline cold start with a token about to expire shows the account`() = runBlocking {
        server.isReachable = false

        openAppWithSessionAboutToExpire()

        assertEquals(DomainSessionStatus.Authenticated(ACCOUNT), settledAccountStatus())
    }

    @Test
    fun `a cold start with a token about to expire and a refused refresh shows the account`() = runBlocking {
        server.refreshRefusal = RefreshRefusal(HttpStatusCode.TooManyRequests, RATE_LIMITED)

        openAppWithSessionAboutToExpire()

        assertEquals(DomainSessionStatus.Authenticated(ACCOUNT), settledAccountStatus())
    }

    @Test
    fun `leaving the app with a token about to expire stops the refused refresh`() = runBlocking {
        server.refreshRefusal = RefreshRefusal(HttpStatusCode.TooManyRequests, RATE_LIMITED)
        openAppWithSessionAboutToExpire()
        awaitRegistrations(SESSION_OBSERVERS)

        moveAppTo(Lifecycle.Event.ON_STOP)

        assertFalse(client.auth.isAutoRefreshRunning)
    }

    @Test
    fun `a token about to expire still uploads the snapshot when its refresh is refused`() = runBlocking {
        server.refreshRefusal = RefreshRefusal(HttpStatusCode.TooManyRequests, RATE_LIMITED)
        openAppWithSessionAboutToExpire()
        startBackup(FakeSnapshotLedger())

        moveAppTo(Lifecycle.Event.ON_STOP)

        assertEquals(CycleEnd.Uploaded, metadata.awaitCycleEnd())
    }

    @Test
    fun `a storage request with no session never leaves the phone`() = runBlocking {
        client.auth.awaitInitialization()

        assertFailsWith<SessionRequiredException> {
            client.storage.from("backups").upload(SNAPSHOT_KEY, "{}".encodeToByteArray())
        }

        assertEquals(emptySet(), server.objects.keys.toSet())
    }

    @Test
    fun `signing out ends the upload in progress and keeps the last good backup`() = runBlocking {
        server.objects += LAST_GOOD_BACKUP
        val orchestrator: BackupOrchestrator = openAppWithAnUploadInProgress()

        DefaultAuthRepository(client).signOut()
        server.uploadGate.complete(Unit)
        orchestrator.awaitIdle()

        assertEquals(LAST_GOOD_BACKUP.keys, server.objects.keys.toSet())
    }

    @Test
    fun `deleting the account at the repository ends the upload in progress`() = runBlocking {
        val orchestrator: BackupOrchestrator = openAppWithAnUploadInProgress()

        DefaultAuthRepository(client).deleteAccount()
        server.uploadGate.complete(Unit)
        orchestrator.awaitIdle()

        assertEquals(emptySet(), server.objects.keys.toSet())
    }

    @Test
    fun `an upload cut before its manifest never marks a backup as done`() = runBlocking {
        val orchestrator: BackupOrchestrator = openAppWithAnUploadInProgress(gatedKeySuffix = ".manifest.json")

        DefaultAuthRepository(client).signOut()
        server.uploadGate.complete(Unit)
        orchestrator.awaitIdle()

        assertEquals(null, metadata.mark(USER_ID))
        assertEquals(setOf(SNAPSHOT_KEY), server.objects.keys.toSet())
    }

    @Test
    fun `signing out during a backup reports no failure, not even for a second request`() = runBlocking {
        val orchestrator: BackupOrchestrator = openAppWithAnUploadInProgress()
        val events: MutableList<BackupEvent> = CopyOnWriteArrayList()
        val succeeded: CompletableDeferred<Unit> = CompletableDeferred()
        scope.launch(Dispatchers.Unconfined) {
            orchestrator.events.collect {
                events += it
                if (it == BackupEvent.Succeeded) succeeded.complete(Unit)
            }
        }
        orchestrator.requestBackup(manual = true)
        val repository = DefaultAuthRepository(client)

        repository.signOut()
        server.uploadGate.complete(Unit)
        withTimeout(DEADLOCK_GUARD) { orchestrator.health.first { !it.canUploadToDestination } }
        orchestrator.awaitIdle()
        repository.signIn("user@example.com", "password")
        withTimeout(DEADLOCK_GUARD) { orchestrator.health.first { it.canUploadToDestination } }
        orchestrator.requestBackup(manual = true)
        withTimeout(DEADLOCK_GUARD) { succeeded.await() }

        assertEquals(listOf<BackupEvent>(BackupEvent.Succeeded), events)
        assertEquals(emptyList(), metadata.failures)
    }

    @Test
    fun `signing out does not wait for the backup to unwind`() = runBlocking {
        val export = UncancellableExport(exportEnd)
        val orchestrator: BackupOrchestrator = openAppDuring(export)

        withTimeout(DEADLOCK_GUARD) { DefaultAuthRepository(client).signOut() }
        val isStillUnwinding: Boolean = orchestrator.isBackingUp.value
        exportEnd.complete(Unit)

        assertEquals(true, isStillUnwinding)
    }

    @Test
    fun `a backup that fails after the sign-out cut it reports no failure`() = runBlocking {
        val export = UncancellableExport(exportEnd, failure = IllegalStateException("the database is closed"))
        val orchestrator: BackupOrchestrator = openAppDuring(export)

        withTimeout(DEADLOCK_GUARD) { DefaultAuthRepository(client).signOut() }
        exportEnd.complete(Unit)
        orchestrator.awaitIdle()

        assertEquals(emptyList(), metadata.failures)
    }

    @Test
    fun `a backup runs after a sign-out that was cancelled cut the last one`() = runBlocking {
        val orchestrator: BackupOrchestrator = openAppWithAnUploadInProgress()
        server.logoutGate = CompletableDeferred()
        val signingOut: Job = scope.launch { DefaultAuthRepository(client).signOut() }
        server.logoutStarted.await()
        server.uploadGate.complete(Unit)
        orchestrator.awaitIdle()

        signingOut.cancelAndJoin()
        val objectsAfterTheSignOut: Set<String> = server.objects.keys.toSet()
        orchestrator.requestBackup(manual = true)

        assertEquals(CycleEnd.Uploaded, metadata.awaitCycleEnd())
        assertEquals(emptySet(), objectsAfterTheSignOut)
    }

    @Test
    fun `the first backup of the next account runs after a switch cut the last one`() = runBlocking {
        val orchestrator: BackupOrchestrator = openAppWithAnUploadInProgress()

        orchestrator.switchAccount()
        server.uploadGate.complete(Unit)
        awaitRegistrations(SESSION_OBSERVERS + 2 * BACKUP_OBSERVERS)
        moveAppTo(Lifecycle.Event.ON_START)
        moveAppTo(Lifecycle.Event.ON_STOP)

        assertEquals(CycleEnd.Uploaded, metadata.awaitCycleEnd())
        assertEquals(setOf(OTHER_USER_ID), server.objects.keys.map { it.substringBefore('/') }.toSet())
    }

    @Test
    fun `the next account can ask for a backup while the last one is still unwinding`() = runBlocking {
        val export = UncancellableExport(exportEnd)
        val orchestrator: BackupOrchestrator = openAppDuring(export)

        orchestrator.switchAccount()
        orchestrator.requestBackup(manual = true)
        exportEnd.complete(Unit)

        assertEquals(CycleEnd.Uploaded, metadata.awaitCycleEnd())
        assertEquals(setOf(OTHER_USER_ID), server.objects.keys.map { it.substringBefore('/') }.toSet())
    }

    @Test
    fun `a request made during a sign-out never runs after it`() = runBlocking {
        val export = UncancellableExport(exportEnd)
        val statusThatLags: Flow<DomainSessionStatus> = MutableStateFlow(DomainSessionStatus.Authenticated(ACCOUNT))
        val orchestrator: BackupOrchestrator = openAppDuring(export, statusThatLags)
        server.logoutGate = CompletableDeferred()
        val signingOut: Job = scope.launch { DefaultAuthRepository(client).signOut() }
        withTimeout(DEADLOCK_GUARD) { server.logoutStarted.await() }

        orchestrator.requestBackup()
        server.logoutGate.complete(Unit)
        signingOut.join()
        exportEnd.complete(Unit)
        val secondRun: Int? = withTimeoutOrNull(FIRST_FRAME) { export.runs.first { it == 2 } }
        orchestrator.awaitIdle()

        assertEquals(emptyList(), metadata.failures)
        assertEquals(null, secondRun)
    }

    @Test
    fun `a manual request made during a sign-out does not turn the next automatic backup manual`() = runBlocking {
        val orchestrator: BackupOrchestrator = openApp(FakeSnapshotLedger())
        val events: MutableList<BackupEvent> = CopyOnWriteArrayList()
        scope.launch(Dispatchers.Unconfined) { orchestrator.events.collect { events += it } }
        server.logoutGate = CompletableDeferred()
        val signingOut: Job = scope.launch { DefaultAuthRepository(client).signOut() }
        withTimeout(DEADLOCK_GUARD) { server.logoutStarted.await() }

        orchestrator.requestBackup(manual = true)
        signingOut.cancelAndJoin()
        orchestrator.requestBackup()
        assertEquals(CycleEnd.Uploaded, metadata.awaitCycleEnd())
        orchestrator.awaitIdle()

        assertEquals(emptyList(), events)
    }

    private suspend fun BackupOrchestrator.switchAccount() {
        metadata.setDestinationDisclosed(OTHER_USER_ID, DISCLOSED_AT)
        server.userSigningIn = OTHER_USER_ID
        val repository = DefaultAuthRepository(client)
        withTimeout(DEADLOCK_GUARD) {
            repository.signOut()
            health.first { !it.canUploadToDestination }
            repository.signIn("other@example.com", "password")
            health.first { it.canUploadToDestination }
        }
    }

    private suspend fun openAppWithAnUploadInProgress(gatedKeySuffix: String = ".json"): BackupOrchestrator {
        val orchestrator: BackupOrchestrator = openApp(FakeSnapshotLedger())
        server.uploadGate = CompletableDeferred()
        server.gatedKeySuffix = gatedKeySuffix
        orchestrator.requestBackup(manual = true)
        withTimeout(DEADLOCK_GUARD) { server.uploadStarted.await() }
        return orchestrator
    }

    private suspend fun openAppDuring(
        export: UncancellableExport,
        status: Flow<DomainSessionStatus> = DefaultAuthRepository(client).sessionStatus,
    ): BackupOrchestrator {
        val orchestrator: BackupOrchestrator = openApp(FakeSnapshotLedger(onExport = export::run), status)
        orchestrator.requestBackup(manual = true)
        withTimeout(DEADLOCK_GUARD) { export.started.await() }
        return orchestrator
    }

    private suspend fun BackupOrchestrator.awaitIdle() {
        withTimeout(DEADLOCK_GUARD) { isBackingUp.first { !it } }
    }

    private suspend fun signInWithNoUploadToRefreshTheToken() {
        sessions.saveSession(session())
        client.auth.awaitInitialization()
        awaitRegistrations(SESSION_OBSERVERS)
    }

    private suspend fun openAppWithExpiredSession() {
        sessions.saveSession(session().copy(expiresAt = Clock.System.now() - 1.hours))
        client.auth.awaitInitialization()
        moveAppTo(Lifecycle.Event.ON_START)
    }

    private suspend fun openAppWithSessionAboutToExpire() {
        sessions.saveSession(session().copy(expiresAt = Clock.System.now() + 5.minutes))
        client.auth
        moveAppTo(Lifecycle.Event.ON_START)
    }

    private suspend fun settledAccountStatus(): DomainSessionStatus = withTimeout(DEADLOCK_GUARD) {
        DefaultAuthRepository(client).sessionStatus.first { it !is DomainSessionStatus.Initializing }
    }

    private suspend fun expireSession() {
        val expired: UserSession = session().copy(expiresAt = Clock.System.now() - 1.hours)
        sessions.saveSession(expired)
        client.auth.setSessionStatus(SessionStatus.Authenticated(expired))
    }

    private fun UserSession.isExpired(): Boolean = expiresAt <= Clock.System.now()

    private suspend inline fun <reified T : SessionStatus> awaitStatus(
        crossinline isExpected: (T) -> Boolean = { true },
    ): T = withTimeout(DEADLOCK_GUARD) { client.auth.sessionStatus.first { it is T && isExpected(it) } as T }

    private suspend fun awaitNoRefreshRunning(): Unit = withTimeout(DEADLOCK_GUARD) {
        while (client.auth.isAutoRefreshRunning) delay(1.milliseconds)
    }

    private suspend fun returnWhileTheMainThreadIsBusy(untilStarted: StateFlow<Int>): Unit =
        withContext(Dispatchers.Main) {
            val startedBefore: Int = untilStarted.value
            process.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_START)
            process.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
            runBlocking { withTimeoutOrNull(FIRST_FRAME) { untilStarted.first { it > startedBefore } } }
        }

    private suspend fun BackupOrchestrator.awaitQueuedCycles(): Unit = coroutineScope {
        val answer: Deferred<BackupEvent> = async(start = CoroutineStart.UNDISPATCHED) { events.first() }
        requestBackup(manual = true)
        withTimeout(DEADLOCK_GUARD) { answer.await() }
    }

    private suspend fun openApp(
        ledger: BackupRepository,
        status: Flow<DomainSessionStatus> = DefaultAuthRepository(client).sessionStatus,
    ): BackupOrchestrator {
        moveAppTo(Lifecycle.Event.ON_START)
        client.auth.awaitInitialization()
        client.auth.importSession(session())
        return startBackup(ledger, status)
    }

    private suspend fun startBackup(
        ledger: BackupRepository,
        status: Flow<DomainSessionStatus> = DefaultAuthRepository(client).sessionStatus,
    ): BackupOrchestrator {
        val orchestrator = BackupOrchestrator(
            backupRepository = ledger,
            isLedgerUntouched = touchedLedgerCheck(),
            uploader = DefaultBackupUploader(client),
            pruner = NothingToPrune,
            undecidedCopies = UndecidedCopies(metadata, copyDecisions, FakeCloudSnapshots()),
            copyDecisions = copyDecisions,
            copyOwnership = copyOwnership,
            metadata = metadata,
            remoteWriteMutex = RemoteWriteMutex(),
            getSessionStatus = GetSessionStatusUseCase(RepositoryShowing(status, DefaultAuthRepository(client))),
            sessionBoundWork = client.sessionBoundWork(),
            appVersion = "2.4.0",
            clock = FixedClock,
            timeZone = TimeZone.UTC,
            externalScope = scope,
            backgroundEvents = backgroundEvents(),
            resumeEvents = resumeEvents(),
            logger = NoOpDiagnosticsLogger(),
        )
        orchestrator.start()
        withTimeout(DEADLOCK_GUARD) { orchestrator.health.first { it.canUploadToDestination } }
        awaitRegistrations(SESSION_OBSERVERS + BACKUP_OBSERVERS)
        return orchestrator
    }

    private suspend fun awaitRegistrations(count: Int) {
        withTimeout(DEADLOCK_GUARD) { process.lifecycle.registrations.first { it >= count } }
    }

    private suspend fun moveAppTo(event: Lifecycle.Event): Unit = withContext(Dispatchers.Main) {
        process.lifecycle.handleLifecycleEvent(event)
    }

    private fun session(): UserSession = UserSession(
        accessToken = "access-token",
        refreshToken = "refresh-token",
        expiresIn = 3600L,
        tokenType = "bearer",
        user = UserInfo(id = USER_ID, aud = "authenticated", email = "user@example.com"),
    )
}

private const val USER_ID = "5f1a2b3c-0000-4000-8000-000000000001"
private const val OTHER_USER_ID: String = "5f1a2b3c-0000-4000-8000-000000000002"
private val LAST_GOOD_BACKUP: Map<String, ByteArray> = mapOf(
    "$USER_ID/backup-v6-2026-08-13T12-00-00Z.json" to byteArrayOf(1),
    "$USER_ID/backup-v6-2026-08-13T12-00-00Z.json.manifest.json" to byteArrayOf(2),
)
private const val SNAPSHOT_KEY: String = "$USER_ID/backup-v6-2026-08-14T12-00-00Z.json"
private val NOW: Instant = Instant.parse("2026-08-14T12:00:00Z")
private val CHANGED_AT: Long = Instant.parse("2026-08-14T10:00:00Z").toEpochMilliseconds()
private val DISCLOSED_AT: Long = Instant.parse("2026-08-01T00:00:00Z").toEpochMilliseconds()
private const val SESSION_OBSERVERS = 1
private const val BACKUP_OBSERVERS = 2
private val EXPORT_OUTLASTING_THE_AUTH_REACTION: Duration = 200.milliseconds
private val DEADLOCK_GUARD: Duration = 30.seconds
private val FIRST_FRAME: Duration = 200.milliseconds
private val REFRESH_DURATION: Duration = 200.milliseconds
private val ACCOUNT = AuthUser(userId = USER_ID, email = "user@example.com")
private const val RATE_LIMITED: String =
    """{"code":429,"error_code":"over_request_rate_limit","msg":"Request rate limit reached"}"""
private const val REFRESH_TOKEN_NOT_FOUND: String =
    """{"code":400,"error_code":"refresh_token_not_found","msg":"Invalid Refresh Token: Refresh Token Not Found"}"""
private const val REFRESHED_TOKEN = "refreshed-access-token"
private val REFRESHED_SESSION: String = sessionOf(USER_ID)

private fun sessionOf(userId: String): String =
    """{"access_token":"$REFRESHED_TOKEN","refresh_token":"next-refresh-token","expires_in":3600,""" +
        """"token_type":"bearer","user":{"id":"$userId","aud":"authenticated"}}"""

private class AndroidLikeMain :
    MainCoroutineDispatcher(),
    AutoCloseable {

    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    val thread: Thread = executor.submit(Callable { Thread.currentThread() }).get()

    override val immediate: MainCoroutineDispatcher = object : MainCoroutineDispatcher() {
        override val immediate: MainCoroutineDispatcher get() = this
        override fun isDispatchNeeded(context: CoroutineContext): Boolean = Thread.currentThread() !== thread
        override fun dispatch(context: CoroutineContext, block: Runnable): Unit = executor.execute(block)
    }

    override fun dispatch(context: CoroutineContext, block: Runnable): Unit = executor.execute(block)

    override fun close(): Unit = executor.shutdown()
}

private class FakeProcess : LifecycleOwner {
    override val lifecycle = ObservedLifecycle(this)
}

private class ObservedLifecycle(owner: LifecycleOwner) : LifecycleRegistry(owner) {

    val registrations: MutableStateFlow<Int> = MutableStateFlow(0)

    override fun addObserver(observer: LifecycleObserver) {
        super.addObserver(observer)
        registrations.value++
    }
}

private object FixedClock : Clock {
    override fun now(): Instant = NOW
}

private object NothingToPrune : BackupPruner {
    override suspend fun prune(): BackupPruneReport =
        BackupPruneReport(foundTakenAt = emptyList(), kept = 1, deleted = 0, failedDeletes = emptyList())
}

private class RepositoryShowing(override val sessionStatus: Flow<DomainSessionStatus>, repository: AuthRepository) :
    AuthRepository by repository

private class UncancellableExport(private val end: CompletableDeferred<Unit>, private val failure: Exception? = null) {

    val started: CompletableDeferred<Unit> = CompletableDeferred()

    val runs: MutableStateFlow<Int> = MutableStateFlow(0)

    suspend fun run() {
        runs.value++
        started.complete(Unit)
        withContext(NonCancellable) { end.await() }
        if (failure != null) throw failure
    }
}

private class FakeSnapshotLedger(private val onExport: suspend () -> Unit = {}) : BackupRepository {

    val exports: MutableStateFlow<Int> = MutableStateFlow(0)

    override suspend fun exportToJson(exportedAt: Long, appVersion: String): String {
        exports.value++
        onExport()
        delay(EXPORT_OUTLASTING_THE_AUTH_REACTION)
        return checkNotNull(javaClass.getResource("/backup/snapshot-v6.json")).readText()
    }

    override suspend fun latestLocalChangeAt(): Long = CHANGED_AT

    override fun observeLatestLocalChangeAt(): Flow<Long?> = emptyFlow()
}

private data class RefreshRefusal(val status: HttpStatusCode, val body: String)

private class FakeSupabase {

    val objects: MutableMap<String, ByteArray> = ConcurrentHashMap()

    @Volatile
    var isReachable: Boolean = true

    @Volatile
    var refreshGate: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    @Volatile
    var refreshRefusal: RefreshRefusal? = null

    @Volatile
    var logoutGate: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    val logoutStarted: CompletableDeferred<Unit> = CompletableDeferred()

    @Volatile
    var uploadGate: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    @Volatile
    var gatedKeySuffix: String = ".json"

    @Volatile
    var userSigningIn: String = USER_ID

    val uploadStarted: CompletableDeferred<Unit> = CompletableDeferred()

    suspend fun MockRequestHandleScope.answer(request: HttpRequestData): HttpResponseData {
        if (!isReachable) throw IOException("network is unreachable")
        val path: String = request.url.encodedPath
        val key: String = path.substringAfter("/backups/", missingDelimiterValue = "")
        return when {
            request.url.parameters["grant_type"] == "password" ->
                respond(sessionOf(userSigningIn), headers = headersOf(HttpHeaders.ContentType, "application/json"))

            path == "/auth/v1/logout" -> {
                logoutStarted.complete(Unit)
                logoutGate.await()
                respondOk()
            }

            path == "/auth/v1/token" -> {
                refreshGate.await()
                val refusal: RefreshRefusal? = refreshRefusal
                respond(
                    content = refusal?.body ?: REFRESHED_SESSION,
                    status = refusal?.status ?: HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }

            key.isEmpty() -> respondOk()

            request.method == HttpMethod.Get -> respond(objects.getValue(key))

            else -> {
                if (key.endsWith(gatedKeySuffix)) awaitUploadGate()
                objects[key] = request.body.toByteArray()
                respond(
                    """{"Id":"object-id","Key":"backups/$key"}""",
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        }
    }

    private suspend fun awaitUploadGate() {
        if (!uploadGate.isCompleted) uploadStarted.complete(Unit)
        uploadGate.await()
    }
}

private sealed interface CycleEnd {
    data object Uploaded : CycleEnd
    data class Failed(val reason: BackupFailureReason) : CycleEnd
}

private class RecordingBackupMetadataStore(private val store: BackupMetadataStore) : BackupMetadataStore by store {

    val failures: MutableList<BackupFailureReason> = CopyOnWriteArrayList()

    private val cycleEnd: CompletableDeferred<CycleEnd> = CompletableDeferred()

    suspend fun awaitCycleEnd(): CycleEnd = withTimeout(DEADLOCK_GUARD) { cycleEnd.await() }

    override fun setMark(userId: String, mark: BackupMark) {
        store.setMark(userId, mark)
        cycleEnd.complete(CycleEnd.Uploaded)
    }

    override fun recordFailure(userId: String, reason: BackupFailureReason): BackupFailureState {
        failures += reason
        cycleEnd.complete(CycleEnd.Failed(reason))
        return store.recordFailure(userId, reason)
    }
}

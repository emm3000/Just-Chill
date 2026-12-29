package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.auth.SessionBoundWork
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.DeleteUserAccountUseCase
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupPruneReport
import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.backup.BackupRecordEraser
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupUploader
import com.emm.justchill.core.domain.shared.backup.DeleteAnswer
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.UndecidedCopies
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.NoOpDiagnosticsLogger
import com.emm.justchill.core.testing.cloudSnapshotTakenAt
import com.emm.justchill.core.testing.touchedLedgerCheck
import com.emm.justchill.shell.SignedInAuthRepository
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.minimalConfig
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.resumable.MemoryResumableCache
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.After
import org.junit.Test
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DeletionStoppedHalfWayTest {

    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
    private val comingBack: MutableSharedFlow<Unit> = MutableSharedFlow()
    private val authRepository = AccountsOfThePhone()
    private val remoteWriteMutex = RemoteWriteMutex()
    private val uploader = UploadsHeard()
    private val copyOfToday: BackupMark =
        BackupMark.uploadedAt(Instant.parse("2026-12-28T09:00:00Z").toEpochMilliseconds())
    private val cyclesTime = TestCoroutineScheduler()
    private val settings = SettingsWithAWindow(MapSettings(ConcurrentHashMap()))
    private val metadata = DefaultBackupMetadataStore(settings).apply {
        setMark(USER_ID, copyOfToday)
        setDestinationDisclosed(USER_ID, DISCLOSED_AT)
    }
    private val survivors = FakeCloudSnapshots()
    private val orchestrator: BackupOrchestrator = orchestratorOfThisProcess()

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `once a copy is gone the next cycle makes another, under the same consent`() = runBlocking {
        orchestrator.start()
        val server = CopiesOnTheServer(TODAY, OLD).apply { refusesToDelete += OLD }

        assertFailsWith<DomainException.BackupsNotErased> { deleteAccountOn(server) }

        assertEquals(listOf(OLD), server.copies)
        survivors.copies = listOf(copyNamed(OLD, Instant.parse("2026-12-01T09:00:00Z")))
        assertEquals(healthWith(mark = null), orchestrator.health.value)
        comingBack.emit(Unit)
        assertEquals(1, uploader.uploads)
    }

    @Test
    fun `while no copy is gone the record stays and no other copy is made`() = runBlocking {
        orchestrator.start()
        val server = CopiesOnTheServer(TODAY, OLD).apply { refusesToDelete += listOf(TODAY, OLD) }

        assertFailsWith<DomainException.BackupsNotErased> { deleteAccountOn(server) }

        assertEquals(listOf(TODAY, OLD), server.deletesAsked)
        assertEquals(listOf(TODAY, OLD), server.copies)
        assertEquals(healthWith(copyOfToday), orchestrator.health.value)
        comingBack.emit(Unit)
        assertEquals(0, uploader.uploads)
    }

    @Test
    fun `a copy deleted with its answer lost is no longer the last copy`() = runBlocking {
        orchestrator.start()
        val server = CopiesOnTheServer(TODAY).apply { losesTheAnswerTo += TODAY }

        val failure: DomainException.BackupsNotErased = assertFailsWith { deleteAccountOn(server) }

        assertEquals(emptyList(), server.copies)
        assertTrue(failure.hasErasedSome)
        assertEquals(healthWith(mark = null), orchestrator.health.value)
    }

    @Test
    fun `a process that dies with the first delete unanswered comes back with no last copy`() = runBlocking {
        orchestrator.start()
        val server = CopiesOnTheServer(TODAY, OLD).apply { answersLate += TODAY }
        val deletion: Job = launch(Dispatchers.Default) { deleteAccountOn(server) }
        server.isLeftWaiting.await()

        val nextProcess: BackupOrchestrator = orchestratorOfThisProcess()
        nextProcess.start()

        assertEquals(healthWith(mark = null), nextProcess.health.value)
        deletion.cancelAndJoin()
    }

    @Test
    fun `a deletion cancelled with the first delete unanswered leaves no last copy`() = runBlocking {
        orchestrator.start()
        val server = CopiesOnTheServer(TODAY, OLD).apply { answersLate += TODAY }
        val deletion: Deferred<Unit> = async(Dispatchers.Default + SupervisorJob()) { deleteAccountOn(server) }
        server.isLeftWaiting.await()

        deletion.cancel()

        assertFailsWith<CancellationException> { deletion.await() }
        assertEquals(listOf(TODAY), server.deletesAsked)
        assertEquals(healthWith(mark = null), orchestrator.health.value)
    }

    @Test
    fun `coming back while a delete is on its way to a refusal leaves the record as it was`() = runBlocking {
        val cycle: BackupOrchestrator = startedOnTheTestsClock()
        val server = CopiesOnTheServer(TODAY).apply {
            answersLate += TODAY
            refusesToDelete += TODAY
        }
        val deletion: Job = launch(Dispatchers.Default) {
            assertFailsWith<DomainException.BackupsNotErased> { deleteAccountOn(server, cycle) }
        }
        server.isLeftWaiting.await()

        val comeback: Job = launch(start = CoroutineStart.UNDISPATCHED) { comingBack.emit(Unit) }
        cyclesTime.runCurrent()
        cyclesTime.advanceTimeBy(LONGER_THAN_THE_LOCK_WAITS)
        comeback.join()
        server.lateAnswer.complete(Unit)
        deletion.join()

        assertEquals(healthWith(copyOfToday), cycle.health.value)
        assertEquals(0, uploader.uploads)
    }

    @Test
    fun `a delete the server refused leaves the last copy to the one after it`() = runBlocking {
        orchestrator.start()
        val server = CopiesOnTheServer(OLD, TODAY).apply {
            refusesToDelete += OLD
            answersLate += TODAY
        }
        val deletion: Job = launch(Dispatchers.Default) { deleteAccountOn(server) }
        server.isLeftWaiting.await()

        val nextProcess: BackupOrchestrator = orchestratorOfThisProcess()
        nextProcess.start()

        assertEquals(healthWith(mark = null), nextProcess.health.value)
        deletion.cancelAndJoin()
    }

    @Test
    fun `a last copy the server refused to delete is still there in the next process`() = runBlocking {
        orchestrator.start()
        val server = CopiesOnTheServer(TODAY).apply { refusesToDelete += TODAY }

        assertFailsWith<DomainException.BackupsNotErased> { deleteAccountOn(server) }

        val nextProcess: BackupOrchestrator = orchestratorOfThisProcess()
        nextProcess.start()
        assertEquals(healthWith(copyOfToday), nextProcess.health.value)
    }

    @Test
    fun `a listing that fails keeps the last copy`() = runBlocking {
        orchestrator.start()
        val server = CopiesOnTheServer(TODAY).apply { refusesToList = true }

        assertFailsWith<DomainException.BackupsNotErased> { deleteAccountOn(server) }

        assertEquals(emptyList(), server.deletesAsked)
        assertEquals(healthWith(copyOfToday), orchestrator.health.value)
    }

    @Test
    fun `a deletion cancelled before a delete leaves keeps the last copy`() = runBlocking {
        orchestrator.start()
        var hasLeft: Boolean = false

        launch(start = CoroutineStart.UNDISPATCHED) {
            currentCoroutineContext().cancel()
            orchestrator.forgetMarkUnlessRefused(USER_ID) {
                hasLeft = true
                DeleteAnswer.Deleted
            }
        }.join()

        assertFalse(hasLeft)
        assertEquals(copyOfToday, metadata.mark(USER_ID))
    }

    @Test
    fun `a cycle that waited in vain and finds its account forgotten records no failure`() = runBlocking {
        val cycle: BackupOrchestrator = startedOnTheTestsClock()
        val failures: List<BackupEvent> = eventsOf(cycle)
        val server = CopiesOnTheServer(TODAY).apply { answersLate += TODAY }
        authRepository.holdsTheIdentity = true
        val deletion: Job = launch(Dispatchers.Default) { deleteAccountOn(server, cycle) }
        server.isLeftWaiting.await()
        cycle.askByHandAndWaitForTheLock()

        server.lateAnswer.complete(Unit)
        authRepository.isAtTheIdentity.await()
        cyclesTime.advanceTimeBy(LONGER_THAN_THE_LOCK_WAITS)

        assertFalse(cycle.isBackingUp.value)
        assertEquals(BackupFailureState.None, metadata.failureState(USER_ID))
        assertEquals(forgotten, cycle.health.value)
        assertEquals(emptyList(), failures)
        deletion.cancelAndJoin()
    }

    @Test
    fun `a cycle that waited in vain for an account that consented again records its failure`() = runBlocking {
        val cycle: BackupOrchestrator = startedOnTheTestsClock()
        val holder: Job = holdTheLock()
        cycle.askByHandAndWaitForTheLock()

        cycle.forget(USER_ID)
        cycle.acknowledgeDestination(requestCycle = false)
        cyclesTime.advanceTimeBy(LONGER_THAN_THE_LOCK_WAITS)

        assertEquals(BackupFailureReason.Busy, cycle.health.value.lastFailureReason)
        holder.cancelAndJoin()
    }

    @Test
    fun `a cycle that waited in vain after another account came in records its failure on its own`() = runBlocking {
        val cycle: BackupOrchestrator = startedOnTheTestsClock()
        val holder: Job = holdTheLock()
        cycle.askByHandAndWaitForTheLock()

        authRepository.signInAs(OTHER_USER_ID)
        cyclesTime.advanceTimeBy(LONGER_THAN_THE_LOCK_WAITS)

        assertEquals(BackupFailureState(1, BackupFailureReason.Busy), metadata.failureState(USER_ID))
        assertEquals(BackupFailureState.None, metadata.failureState(OTHER_USER_ID))
        assertEquals(forgotten, cycle.health.value)
        holder.cancelAndJoin()
    }

    @Test
    fun `an account forgotten while the failure of its cycle is being written keeps none of it`() = runBlocking {
        val cycle: BackupOrchestrator = startedOnTheTestsClock()
        val holder: Job = holdTheLock()
        cycle.askByHandAndWaitForTheLock()
        val forgetting = Thread { cycle.forget(USER_ID) }
        settings.beforeAFailureIsWritten = {
            forgetting.start()
            forgetting.awaitBlockedOrEnded()
        }

        cyclesTime.advanceTimeBy(LONGER_THAN_THE_LOCK_WAITS)
        forgetting.join()

        assertEquals(BackupFailureState.None, metadata.failureState(USER_ID))
        assertEquals(forgotten, cycle.health.value)
        holder.cancelAndJoin()
    }

    private fun Thread.awaitBlockedOrEnded() {
        while (state != Thread.State.BLOCKED && state != Thread.State.TERMINATED) Thread.onSpinWait()
    }

    private fun startedOnTheTestsClock(): BackupOrchestrator {
        val started: BackupOrchestrator =
            orchestratorOfThisProcess(CoroutineScope(StandardTestDispatcher(cyclesTime) + scope.coroutineContext.job))
        started.start()
        cyclesTime.runCurrent()
        return started
    }

    private fun CoroutineScope.holdTheLock(): Job =
        launch(start = CoroutineStart.UNDISPATCHED) { remoteWriteMutex.withLock { awaitCancellation() } }

    private fun BackupOrchestrator.askByHandAndWaitForTheLock() {
        requestBackup(manual = true)
        cyclesTime.runCurrent()
        assertTrue(isBackingUp.value)
    }

    private fun eventsOf(cycle: BackupOrchestrator): List<BackupEvent> {
        val heard: MutableList<BackupEvent> = CopyOnWriteArrayList()
        scope.launch { cycle.events.collect(heard::add) }
        return heard
    }

    private fun orchestratorOfThisProcess(externalScope: CoroutineScope = scope): BackupOrchestrator {
        val metadata = DefaultBackupMetadataStore(settings)
        val copyDecisions = DefaultCopyDecisionStore(settings)
        val copyOwnership = DefaultCopyOwnershipStore(settings)
        return BackupOrchestrator(
            backupRepository = LedgerChangedAfterTheCopy,
            isLedgerUntouched = touchedLedgerCheck(),
            uploader = uploader,
            pruner = NoOldCopies,
            undecidedCopies = UndecidedCopies(metadata, copyDecisions, survivors),
            copyDecisions = copyDecisions,
            copyOwnership = copyOwnership,
            metadata = metadata,
            remoteWriteMutex = remoteWriteMutex,
            getSessionStatus = GetSessionStatusUseCase(authRepository),
            sessionBoundWork = SessionBoundWork(),
            appVersion = "1.0",
            clock = LaterThatDay,
            timeZone = TimeZone.UTC,
            externalScope = externalScope,
            backgroundEvents = emptyFlow(),
            resumeEvents = comingBack,
            logger = NoOpDiagnosticsLogger(),
        )
    }

    private fun healthWith(mark: BackupMark?): BackupHealth = BackupHealth(
        mark = mark,
        consecutiveFailures = 0,
        lastFailureReason = null,
        canUploadToDestination = true,
        isAwaitingCopyDecision = false,
        isAnotherPhoneWriting = false,
    )

    private fun copyNamed(fileName: String, takenAt: Instant): CloudSnapshot =
        cloudSnapshotTakenAt(takenAt.toLocalDateTime(TimeZone.UTC), USER_ID).copy(fileName = fileName)

    private suspend fun deleteAccountOn(server: CopiesOnTheServer, record: BackupRecordEraser = orchestrator) {
        DeleteUserAccountUseCase(
            authRepository = authRepository,
            backupEraser = DefaultBackupEraser(clientOf(server), record),
            backupRecordEraser = record,
            remoteWriteMutex = remoteWriteMutex,
            logger = NoOpDiagnosticsLogger(),
        )()
    }

    @OptIn(SupabaseExperimental::class)
    private suspend fun clientOf(server: CopiesOnTheServer): SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://project.supabase.co",
        supabaseKey = "test-anon-key",
    ) {
        requestTimeout = Duration.INFINITE
        httpEngine = MockEngine { request -> with(server) { answer(request) } }
        install(Auth) { minimalConfig() }
        install(Storage) { resumable { cache = MemoryResumableCache() } }
    }.also { client ->
        client.auth.awaitInitialization()
        client.auth.importSession(session, autoRefresh = false)
    }

    private companion object {
        const val USER_ID: String = "ana"
        const val OTHER_USER_ID: String = "berta"
        val LONGER_THAN_THE_LOCK_WAITS: Duration = 31.seconds
        val forgotten = BackupHealth(
            mark = null,
            consecutiveFailures = 0,
            lastFailureReason = null,
            canUploadToDestination = false,
            isAwaitingCopyDecision = false,
            isAnotherPhoneWriting = false,
        )
        const val DISCLOSED_AT: Long = 1_786_000_000_000L
        const val TODAY: String = "backup-v6-2026-12-28T09-00-00Z.json"
        const val OLD: String = "backup-v6-2026-12-01T09-00-00Z.json"
        val session: UserSession = UserSession(
            accessToken = "access-token",
            refreshToken = "refresh-token",
            expiresIn = 3600L,
            tokenType = "bearer",
            user = UserInfo(id = USER_ID, aud = "authenticated"),
        )
    }
}

private class SettingsWithAWindow(private val stored: Settings) : Settings by stored {

    var beforeAFailureIsWritten: () -> Unit = {}

    override fun putString(key: String, value: String) {
        if (key.startsWith("backup_failure_")) beforeAFailureIsWritten()
        stored.putString(key, value)
    }
}

private class AccountsOfThePhone : AuthRepository by SignedInAuthRepository() {

    override val sessionStatus: MutableStateFlow<SessionStatus> = MutableStateFlow(authenticated("ana"))
    val isAtTheIdentity: CompletableDeferred<Unit> = CompletableDeferred()

    @Volatile
    var holdsTheIdentity: Boolean = false

    fun signInAs(userId: String) {
        sessionStatus.value = authenticated(userId)
    }

    override suspend fun deleteAccount() {
        isAtTheIdentity.complete(Unit)
        if (holdsTheIdentity) awaitCancellation()
    }

    private fun authenticated(userId: String): SessionStatus =
        SessionStatus.Authenticated(AuthUser(userId = userId, email = "$userId@example.com"))
}

private class CopiesOnTheServer(vararg names: String) {

    val copies: MutableList<String> = names.toMutableList()
    val refusesToDelete: MutableSet<String> = mutableSetOf()
    val losesTheAnswerTo: MutableSet<String> = mutableSetOf()
    val answersLate: MutableSet<String> = mutableSetOf()
    var refusesToList: Boolean = false
    val isLeftWaiting: CompletableDeferred<Unit> = CompletableDeferred()
    val lateAnswer: CompletableDeferred<Unit> = CompletableDeferred()
    val deletesAsked: MutableList<String> = CopyOnWriteArrayList()

    suspend fun MockRequestHandleScope.answer(request: HttpRequestData): HttpResponseData {
        val body: String = request.body.toByteArray().decodeToString()
        return if (request.method == HttpMethod.Delete) {
            answerDelete(copies.first { copy: String -> copy in body })
        } else if (refusesToList) {
            json("""{"message":"boom"}""", HttpStatusCode.InternalServerError)
        } else {
            json(if ("\"offset\":0" in body) copies.toListing() else "[]")
        }
    }

    private suspend fun MockRequestHandleScope.answerDelete(name: String): HttpResponseData {
        deletesAsked += name
        val isRefused: Boolean = name in refusesToDelete
        if (!isRefused) copies -= name
        if (name in losesTheAnswerTo) throw IOException("connection reset")
        if (name in answersLate) {
            isLeftWaiting.complete(Unit)
            lateAnswer.await()
        }
        return if (isRefused) json(ACCESS_DENIED, HttpStatusCode.BadRequest) else json("[]")
    }

    private fun MockRequestHandleScope.json(
        content: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ): HttpResponseData = respond(content, status, headersOf(HttpHeaders.ContentType, "application/json"))

    private fun List<String>.toListing(): String = joinToString(prefix = "[", postfix = "]") { name: String ->
        """{"name":"$name","id":"$name","metadata":{},""" +
            """"created_at":"$DAY","updated_at":"$DAY","last_accessed_at":"$DAY"}"""
    }

    private companion object {
        const val ACCESS_DENIED: String =
            """{"statusCode":"403","code":"AccessDenied","error":"AccessDenied","message":"boom"}"""
        const val DAY: String = "2026-12-28T09:00:00Z"
    }
}

private class UploadsHeard : BackupUploader {

    var uploads: Int = 0
        private set

    override suspend fun upload(userId: String, fileName: String, payload: String) {
        uploads++
    }
}

private object NoOldCopies : BackupPruner {
    override suspend fun prune(): BackupPruneReport = BackupPruneReport(
        foundTakenAt = emptyList(),
        kept = 1,
        deleted = 0,
        failedDeletes = emptyList(),
    )
}

private object LedgerChangedAfterTheCopy : BackupRepository {
    override suspend fun exportToJson(exportedAt: Long, appVersion: String): String = "{}"
    override suspend fun latestLocalChangeAt(): Long = Instant.parse("2026-12-28T10:00:00Z").toEpochMilliseconds()
    override fun observeLatestLocalChangeAt(): Flow<Long?> = emptyFlow()
}

private object LaterThatDay : Clock {
    override fun now(): Instant = Instant.parse("2026-12-28T11:00:00Z")
}

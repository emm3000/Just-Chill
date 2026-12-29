package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.auth.SessionBoundWork
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupPruneReport
import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupUploader
import com.emm.justchill.core.domain.shared.backup.cloud.UndecidedCopies
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.touchedLedgerCheck
import com.russhwolf.settings.MapSettings
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.TimeZone
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class BackupOrchestratorHealthTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val backupRepository = mockk<BackupRepository>(relaxed = true)
    private val uploader = mockk<BackupUploader>(relaxed = true)
    private val pruner = mockk<BackupPruner>(relaxed = true)
    private val copyDecisions = DefaultCopyDecisionStore(MapSettings())
    private val metadata = mockk<BackupMetadataStore>(relaxed = true)
    private val getSessionStatus = mockk<GetSessionStatusUseCase>(relaxed = true)
    private val logger = mockk<DiagnosticsLogger>(relaxed = true)

    private val sessionFlow = MutableStateFlow<SessionStatus>(SessionStatus.Initializing)
    private val backgroundFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    private val resumeFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 8)

    private val failures = mutableMapOf<String, BackupFailureState>()

    private val disclosed = mutableMapOf(USER_ID to DISCLOSED_AT)

    @Before
    fun setUp() {
        every { metadata.destinationDisclosedAt(any()) } answers { disclosed[firstArg<String>()] }
        every { metadata.setDestinationDisclosed(any(), any()) } answers {
            disclosed[firstArg()] = secondArg()
        }
        every { getSessionStatus.invoke() } returns sessionFlow
        coEvery { backupRepository.exportToJson(any(), any()) } returns PAYLOAD
        coEvery { pruner.prune() } returns BackupPruneReport(
            kept = 1,
            deleted = 0,
            failedDeletes = emptyList(),
        )
        every { metadata.mark(any()) } returns null
        every { metadata.failureState(any()) } answers { failures[firstArg()] ?: BackupFailureState.None }
        every { metadata.recordFailure(any(), any()) } answers {
            val userId = firstArg<String>()
            val next = BackupFailureState(
                consecutiveFailures = (failures[userId]?.consecutiveFailures ?: 0) + 1,
                lastReason = secondArg(),
            )
            failures[userId] = next
            next
        }
        every { metadata.clearFailures(any()) } answers { failures -= firstArg<String>() }
        every { metadata.clearFailuresOfEveryAccount() } answers { failures.clear() }
    }

    private fun orchestratorOn(scope: CoroutineScope): WiredBackup = wiredBackup(
        backupRepository = backupRepository,
        isLedgerUntouched = touchedLedgerCheck(),
        uploader = uploader,
        pruner = pruner,
        undecidedCopies = UndecidedCopies(metadata, copyDecisions, FakeCloudSnapshots()),
        copyDecisions = copyDecisions,
        metadata = metadata,
        remoteWriteMutex = RemoteWriteMutex(),
        getSessionStatus = getSessionStatus,
        sessionBoundWork = SessionBoundWork(),
        appVersion = APP_VERSION,
        clock = fixedClock(NOW),
        timeZone = TimeZone.UTC,
        externalScope = scope,
        backgroundEvents = backgroundFlow,
        resumeEvents = resumeFlow,
        logger = logger,
    )

    private fun TestScope.buildOrchestrator(): WiredBackup =
        orchestratorOn(CoroutineScope(StandardTestDispatcher(testScheduler) + SupervisorJob()))

    private fun TestScope.authenticate() {
        sessionFlow.value = SessionStatus.Authenticated(AuthUser(userId = USER_ID, email = "a@b.com"))
        advanceUntilIdle()
    }

    @Test
    fun `an expired session being refreshed keeps the health of its account`() = runTest(testDispatcher) {
        failures[USER_ID] = BackupFailureState(2, BackupFailureReason.Network)
        val orchestrator: WiredBackup = buildOrchestrator()
        orchestrator.start()
        authenticate()

        sessionFlow.value = SessionStatus.Initializing
        advanceUntilIdle()

        assertEquals(health(null, 2, BackupFailureReason.Network), orchestrator.health.value)
    }

    @Test
    fun `signing in publishes the streak this account already had on disk`() = runTest(testDispatcher) {
        val lastSuccess = Instant.parse("2026-08-10T12:00:00Z").toEpochMilliseconds()
        every { metadata.mark(USER_ID) } returns BackupMark.uploadedAt(lastSuccess)
        failures[USER_ID] = BackupFailureState(2, BackupFailureReason.Network)

        val orchestrator = buildOrchestrator()
        orchestrator.start()

        assertEquals(BackupHealth.None, orchestrator.health.value, "Nothing is known before a session resolves")

        authenticate()

        assertEquals(health(lastSuccess, 2, BackupFailureReason.Network), orchestrator.health.value)
    }

    @Test
    fun `a snapshot brought back ends the streak of failed uploads`() = runTest(testDispatcher) {
        failures[USER_ID] = BackupFailureState(2, BackupFailureReason.Network)
        val orchestrator: WiredBackup = buildOrchestrator()
        orchestrator.start()
        authenticate()
        val mark: BackupMark = BackupMark.uploadedAt(CHANGED_AT)
        every { metadata.mark(USER_ID) } returns mark

        orchestrator.record(USER_ID, mark)

        assertEquals(health(CHANGED_AT, 0, null), orchestrator.health.value)
    }

    @Test
    fun `signing out publishes None rather than leaving the previous account's streak on screen`() =
        runTest(testDispatcher) {
            failures[USER_ID] = BackupFailureState(3, BackupFailureReason.Unverified)

            val orchestrator = buildOrchestrator()
            orchestrator.start()
            authenticate()
            assertEquals(3, orchestrator.health.value.consecutiveFailures)

            sessionFlow.value = SessionStatus.NotAuthenticated
            advanceUntilIdle()

            assertEquals(BackupHealth.None, orchestrator.health.value)
        }

    @Test
    fun `consecutive failures increment and health names the newest reason`() = runTest(testDispatcher) {
        coEvery { backupRepository.latestLocalChangeAt() } returns CHANGED_AT
        coEvery { uploader.upload(any(), any(), any()) } throws
            DomainException.NetworkUnavailable(RuntimeException("no net"))

        val orchestrator = buildOrchestrator()
        orchestrator.start()
        authenticate()

        backgroundFlow.emit(Unit)
        advanceUntilIdle()
        assertEquals(health(null, 1, BackupFailureReason.Network), orchestrator.health.value)

        coEvery { uploader.upload(any(), any(), any()) } throws
            DomainException.ValidationError("read back does not match", ValidationCode.BackupUploadUnverified)
        resumeFlow.emit(Unit)
        advanceUntilIdle()

        assertEquals(health(null, 2, BackupFailureReason.Unverified), orchestrator.health.value)
    }

    @Test
    fun `a phone with no network is not tried again while the app stays in front`() = runTest(testDispatcher) {
        coEvery { backupRepository.latestLocalChangeAt() } returns CHANGED_AT
        coEvery { uploader.upload(any(), any(), any()) } throws
            DomainException.NetworkUnavailable(RuntimeException("no net"))
        val process = CoroutineScope(StandardTestDispatcher(testScheduler) + SupervisorJob())
        val orchestrator: WiredBackup = orchestratorOn(process)
        orchestrator.start()
        authenticate()
        resumeFlow.emit(Unit)

        advanceTimeBy(1.days)
        process.cancel()

        coVerify(exactly = 1) { uploader.upload(any(), any(), any()) }
    }

    @Test
    fun `a verified success clears the streak and publishes the new watermark`() = runTest(testDispatcher) {
        coEvery { backupRepository.latestLocalChangeAt() } returns CHANGED_AT
        coEvery { uploader.upload(any(), any(), any()) } throws
            DomainException.NetworkUnavailable(RuntimeException("no net"))
        failures[USER_ID] = BackupFailureState(4, BackupFailureReason.Serialization)
        val recorded: MutableList<BackupMark> = mutableListOf()
        every { metadata.mark(USER_ID) } answers { recorded.lastOrNull() }
        every { metadata.setMark(USER_ID, any()) } answers { recorded += secondArg<BackupMark>() }

        val orchestrator = buildOrchestrator()
        orchestrator.start()
        authenticate()

        backgroundFlow.emit(Unit)
        advanceUntilIdle()
        assertEquals(5, orchestrator.health.value.consecutiveFailures)

        coEvery { uploader.upload(any(), any(), any()) } returns Unit
        resumeFlow.emit(Unit)
        advanceUntilIdle()

        verify(exactly = 1) { metadata.clearFailures(USER_ID) }
        assertEquals(health(NOW.toEpochMilliseconds(), 0, null), orchestrator.health.value)
    }

    @Test
    fun `an owner-changed refusal after a verified upload increments no streak`() = runTest(testDispatcher) {
        coEvery { backupRepository.latestLocalChangeAt() } returns CHANGED_AT
        coEvery { uploader.upload(USER_ID, any(), any()) } coAnswers {
            sessionFlow.value = SessionStatus.NotAuthenticated
            delay(1)
        }

        val orchestrator = buildOrchestrator()
        orchestrator.start()
        authenticate()

        backgroundFlow.emit(Unit)
        advanceUntilIdle()

        verify(exactly = 0) { metadata.recordFailure(any(), any()) }
        verify(exactly = 0) { metadata.clearFailures(any()) }
        assertEquals(BackupHealth.None, orchestrator.health.value)
    }

    @Test
    fun `a failure after an account switch is booked against the account that ran the cycle, not the new one`() =
        runTest(testDispatcher) {
            coEvery { backupRepository.latestLocalChangeAt() } returns CHANGED_AT
            coEvery { backupRepository.exportToJson(any(), any()) } coAnswers {
                sessionFlow.value = SessionStatus.Authenticated(AuthUser(userId = OTHER_USER_ID, email = "b@b.com"))
                delay(1)
                PAYLOAD
            }
            coEvery { uploader.upload(USER_ID, any(), any()) } throws DomainException.Unauthorized(OWNER_CHANGED)

            val orchestrator = buildOrchestrator()
            orchestrator.start()
            authenticate()

            backgroundFlow.emit(Unit)
            advanceUntilIdle()

            verify(exactly = 1) { metadata.recordFailure(USER_ID, BackupFailureReason.Unauthorized) }
            verify(exactly = 0) { metadata.recordFailure(OTHER_USER_ID, any()) }
            assertEquals(
                BackupHealth.None,
                orchestrator.health.value,
                "The account that just signed in must not inherit the previous one's failure",
            )
        }

    @Test
    fun `a request refused for having no session increments nobody's streak`() = runTest(testDispatcher) {
        val orchestrator = buildOrchestrator()
        orchestrator.start()

        sessionFlow.value = SessionStatus.NotAuthenticated
        advanceUntilIdle()

        orchestrator.requestBackup(manual = true)
        advanceUntilIdle()

        verify(exactly = 0) { metadata.recordFailure(any(), any()) }
    }

    @Test
    fun `each failure logs its own named reason and the streak it produced`() = runTest(testDispatcher) {
        coEvery { backupRepository.latestLocalChangeAt() } returns CHANGED_AT
        coEvery { uploader.upload(any(), any(), any()) } throws
            DomainException.SerializationError(RuntimeException("bad manifest"))

        val orchestrator = buildOrchestrator()
        orchestrator.start()
        authenticate()

        backgroundFlow.emit(Unit)
        advanceUntilIdle()

        verify(exactly = 1) {
            logger.warn(
                match { it.startsWith(CYCLE_FAILED) && it.contains("reason=Serialization") && it.contains(STREAK_1) },
                any(),
            )
        }

        coEvery { uploader.upload(any(), any(), any()) } throws
            DomainException.NetworkUnavailable(RuntimeException("no net"))
        resumeFlow.emit(Unit)
        advanceUntilIdle()

        verify(exactly = 1) {
            logger.warn(
                match { it.startsWith(CYCLE_FAILED) && it.contains("reason=Network") && it.contains(STREAK_2) },
                any(),
            )
        }
    }

    @Test
    fun `a sign-out inside publishHealth leaves no stale account health`() = runBlocking {
        coEvery { backupRepository.latestLocalChangeAt() } returns CHANGED_AT
        coEvery { uploader.upload(any(), any(), any()) } throws
            DomainException.NetworkUnavailable(RuntimeException("no net"))

        lateinit var orchestrator: WiredBackup
        var signedOutMidPublish = false
        every { metadata.mark(USER_ID) } answers {
            if (failures.containsKey(USER_ID) && !signedOutMidPublish) {
                signedOutMidPublish = true
                sessionFlow.value = SessionStatus.NotAuthenticated
                runBlocking {
                    awaitOrFail("the sign-out to reach the orchestrator") {
                        orchestrator.health.first { it == BackupHealth.None }
                    }
                }
            }
            BackupMark.uploadedAt(LAST_SUCCESS)
        }

        val multithreadedScope: CoroutineScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            orchestrator = orchestratorOn(multithreadedScope)
            orchestrator.start()
            sessionFlow.value = SessionStatus.Authenticated(AuthUser(userId = USER_ID, email = "a@b.com"))
            awaitOrFail("the orchestrator to subscribe to its triggers") {
                backgroundFlow.subscriptionCount.first { it > 0 }
            }
            val cycle = multithreadedScope.watchBackupCycles(orchestrator)

            backgroundFlow.emit(Unit)
            awaitOrFail("the cycle to start") { cycle.started.await() }
            awaitOrFail("the cycle to finish") { cycle.finished.await() }

            assertTrue(signedOutMidPublish, "The test never reached publishHealth's window")
            assertEquals(
                BackupHealth.None,
                orchestrator.health.value,
                "A signed-out device must not be showing the departed account's backup health",
            )
        } finally {
            multithreadedScope.cancel()
        }
    }

    @Test
    fun `an undisclosed destination is published as such so Perfil can ask`() = runTest(testDispatcher) {
        disclosed.clear()
        every { metadata.mark(USER_ID) } returns BackupMark.uploadedAt(LAST_SUCCESS)

        val orchestrator = buildOrchestrator()
        orchestrator.start()
        authenticate()

        assertEquals(
            BackupHealth(
                BackupMark.uploadedAt(LAST_SUCCESS),
                0,
                null,
                canUploadToDestination = false,
                isAwaitingCopyDecision = false,
            ),
            orchestrator.health.value,
        )

        orchestrator.acknowledgeDestination()
        advanceUntilIdle()

        assertTrue(orchestrator.health.value.canUploadToDestination)
    }

    @Test
    fun `forgetting an account publishes that it has no copy to show`() = runTest(testDispatcher) {
        var mark: BackupMark? = BackupMark.uploadedAt(LAST_SUCCESS)
        every { metadata.mark(USER_ID) } answers { mark }
        every { metadata.clear(USER_ID) } answers {
            mark = null
            failures.clear()
            disclosed.clear()
        }
        val orchestrator: WiredBackup = buildOrchestrator()
        orchestrator.start()
        authenticate()
        assertEquals(health(LAST_SUCCESS, 0, null), orchestrator.health.value)

        orchestrator.forget(USER_ID)

        assertEquals(
            BackupHealth.None,
            orchestrator.health.value,
        )
    }

    private fun health(snapshotTakenAt: Long?, consecutiveFailures: Int, lastFailureReason: BackupFailureReason?) =
        BackupHealth(
            snapshotTakenAt?.let(BackupMark::uploadedAt),
            consecutiveFailures,
            lastFailureReason,
            canUploadToDestination = true,
            isAwaitingCopyDecision = false,
        )

    private class CycleWatch {
        val started = CompletableDeferred<Unit>()
        val finished = CompletableDeferred<Unit>()
    }

    private suspend fun CoroutineScope.watchBackupCycles(orchestrator: WiredBackup): CycleWatch {
        val watch = CycleWatch()
        val subscribed = CompletableDeferred<Unit>()
        launch {
            orchestrator.isBackingUp
                .onSubscription { subscribed.complete(Unit) }
                .collect { backingUp ->
                    if (backingUp) {
                        watch.started.complete(Unit)
                    } else if (watch.started.isCompleted) {
                        watch.finished.complete(Unit)
                    }
                }
        }
        awaitOrFail("the cycle watcher to subscribe") { subscribed.await() }
        return watch
    }

    private suspend fun <T : Any> awaitOrFail(what: String, emission: suspend () -> T): T =
        withTimeoutOrNull(DEADLOCK_GUARD) { emission() } ?: fail("Waited in vain for $what")

    private fun fixedClock(instant: Instant): Clock = object : Clock {
        override fun now(): Instant = instant
    }

    private companion object {
        val NOW: Instant = Instant.parse("2026-08-14T12:00:00Z")
        val CHANGED_AT: Long = Instant.parse("2026-08-14T10:00:00Z").toEpochMilliseconds()
        const val USER_ID = "uid-1"
        const val OTHER_USER_ID = "uid-2"
        const val APP_VERSION = "2.4.0"
        val LAST_SUCCESS: Long = Instant.parse("2026-08-10T12:00:00Z").toEpochMilliseconds()
        val DISCLOSED_AT: Long = Instant.parse("2026-08-01T00:00:00Z").toEpochMilliseconds()
        const val CYCLE_FAILED = "backup cycle failed"
        const val STREAK_1 = "consecutive failures=1"
        const val STREAK_2 = "consecutive failures=2"
        val DEADLOCK_GUARD = 30.seconds
        const val OWNER_CHANGED = "Snapshot backup failed: the signed-in account changed"
        const val PAYLOAD = """{"schemaVersion":3}"""
    }
}

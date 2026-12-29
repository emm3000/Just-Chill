package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.auth.SessionBoundWork
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupPruneReport
import com.emm.justchill.core.domain.shared.backup.BackupPruner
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.After
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ThirtyDaysOfCopiesTest {

    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
    private val comingBack: MutableSharedFlow<Unit> = MutableSharedFlow()
    private val clock = DayByDay(CONSENT_AT)
    private val cloud = FakeCloudSnapshots()
    private val uploader = UploadsToTheCloud(cloud)
    private val settings = MapSettings()
    private val metadata = DefaultBackupMetadataStore(settings)
    private val copyDecisions = DefaultCopyDecisionStore(settings)
    private val copyOwnership = DefaultCopyOwnershipStore(settings)
    private var orchestrator: WiredBackup = startedPhone()

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `a deletion that left an old copy behind holds no copy`() {
        consentWithoutACopy()
        metadata.setMark(USER_ID, BackupMark.uploadedAt(CONSENT_AT.toEpochMilliseconds()))
        cloud.copies = listOf(copyTakenAt(CONSENT_AT + 10.minutes))

        runBlocking { orchestrator.forgetMarkUnlessRefused(USER_ID) { DeleteAnswer.Deleted } }
        liveThirtyDays()

        assertEquals(30, uploader.landed.size)
        assertFalse(orchestrator.health.value.isAwaitingCopyDecision)
    }

    @Test
    fun `another phone that copied first is told, and nothing covers its copy`() {
        consentWithoutACopy()
        cloud.copies = listOf(copyTakenAt(CONSENT_AT + 10.minutes))

        liveThirtyDays()

        assertEquals(emptyList(), uploader.landed)
        assertTrue(orchestrator.health.value.isAwaitingCopyDecision)
    }

    @Test
    fun `a first copy whose answer was lost is this phone's own`() {
        consentWithoutACopy()
        uploader.losesTheNextAnswer = true

        liveThirtyDays()

        assertEquals(30, uploader.landed.size)
        assertNull(orchestrator.health.value.lastFailureReason)
        assertFalse(orchestrator.health.value.isAwaitingCopyDecision)
    }

    @Test
    fun `keeping this phone offline is remembered when the internet comes back`() {
        cloud.copies = listOf(copyTakenAt(CONSENT_AT + 10.minutes))
        cloud.listFailure = offline
        uploader.failure = offline
        orchestrator.keepThisPhone(clock.now())
        orchestrator.acknowledgeDestination(requestCycle = true)
        assertEquals(emptyList(), uploader.landed)

        cloud.listFailure = null
        uploader.failure = null
        orchestrator = startedPhone()
        liveThirtyDays()

        assertEquals(30, uploader.landed.size)
        assertFalse(orchestrator.health.value.isAwaitingCopyDecision)
    }

    @Test
    fun `uploads that fail after keeping this phone keep no names`() {
        orchestrator.keepThisPhone(clock.now())
        consentWithoutACopy()
        uploader.failure = offline

        liveThirtyDays()

        assertEquals(emptySet(), copyDecisions.namesWrittenHere(USER_ID))
    }

    @Test
    fun `a copy of a phone whose clock is behind is told as well`() {
        consentWithoutACopy()
        cloud.copies = listOf(copyTakenAt(CONSENT_AT - 10.minutes))

        liveThirtyDays()

        assertEquals(emptyList(), uploader.landed)
        assertTrue(orchestrator.health.value.isAwaitingCopyDecision)
    }

    @Test
    fun `the wait is still told after the app starts again with no internet`() {
        consentWithoutACopy()
        cloud.copies = listOf(copyTakenAt(CONSENT_AT + 10.minutes))
        liveThirtyDays()
        cloud.listFailure = offline

        orchestrator = startedPhone()

        assertTrue(orchestrator.health.value.isAwaitingCopyDecision)
    }

    @Test
    fun `bringing a copy back ends the wait`() {
        consentWithoutACopy()
        cloud.copies = listOf(copyTakenAt(CONSENT_AT + 10.minutes))
        liveThirtyDays()

        orchestrator.record(USER_ID, BackupMark.uploadedAt(clock.now().toEpochMilliseconds()))

        assertFalse(orchestrator.health.value.isAwaitingCopyDecision)
    }

    private fun consentWithoutACopy(): Unit = orchestrator.acknowledgeDestination(requestCycle = false)

    private fun liveThirtyDays(): Unit = runBlocking {
        repeat(30) {
            clock.today += 1.days
            comingBack.emit(Unit)
        }
    }

    private fun startedPhone(): WiredBackup = wiredBackup(
        backupRepository = LedgerThatChangesEveryDay(clock),
        isLedgerUntouched = touchedLedgerCheck(),
        uploader = uploader,
        pruner = EveryCopyKept,
        undecidedCopies = UndecidedCopies(metadata, copyDecisions, cloud),
        copyDecisions = copyDecisions,
        copyOwnership = copyOwnership,
        metadata = metadata,
        remoteWriteMutex = RemoteWriteMutex(),
        getSessionStatus = GetSessionStatusUseCase(SignedInAuthRepository()),
        sessionBoundWork = SessionBoundWork(),
        appVersion = "1.0",
        clock = clock,
        timeZone = TimeZone.UTC,
        externalScope = scope,
        backgroundEvents = emptyFlow(),
        resumeEvents = comingBack,
        logger = NoOpDiagnosticsLogger(),
    ).also(WiredBackup::start)
}

private const val USER_ID: String = "ana"
private val CONSENT_AT: Instant = Instant.parse("2026-12-28T09:00:00Z")
private val offline: DomainException = DomainException.NetworkUnavailable(IllegalStateException("offline"))

private fun copyTakenAt(takenAt: Instant): CloudSnapshot =
    cloudSnapshotTakenAt(takenAt.toLocalDateTime(TimeZone.UTC), USER_ID).copy(fileName = backupSnapshotName(takenAt))

private class DayByDay(var today: Instant) : Clock {
    override fun now(): Instant = today
}

private class UploadsToTheCloud(private val cloud: FakeCloudSnapshots) : BackupUploader {

    var landed: List<String> = emptyList()
        private set
    var losesTheNextAnswer: Boolean = false
    var failure: DomainException? = null

    override suspend fun upload(userId: String, fileName: String, payload: String) {
        failure?.let { refusal: DomainException -> throw refusal }
        landed += fileName
        cloud.copies += copyTakenAt(CONSENT_AT).copy(fileName = fileName)
        if (losesTheNextAnswer) {
            losesTheNextAnswer = false
            throw offline
        }
    }
}

private object EveryCopyKept : BackupPruner {
    override suspend fun prune(): BackupPruneReport =
        BackupPruneReport(foundTakenAt = emptyList(), kept = 1, deleted = 0, failedDeletes = emptyList())
}

private class LedgerThatChangesEveryDay(private val clock: Clock) : BackupRepository {
    override suspend fun exportToJson(exportedAt: Long, appVersion: String): String = "{}"
    override suspend fun latestLocalChangeAt(): Long = clock.now().toEpochMilliseconds()
    override fun observeLatestLocalChangeAt(): Flow<Long?> = emptyFlow()
}

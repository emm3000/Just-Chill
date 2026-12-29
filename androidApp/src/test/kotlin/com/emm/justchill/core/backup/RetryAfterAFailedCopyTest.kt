package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.auth.SessionBoundWork
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupPruneReport
import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupUploader
import com.emm.justchill.core.domain.shared.backup.DeleteAnswer
import com.emm.justchill.core.domain.shared.backup.cloud.UndecidedCopies
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.NoOpDiagnosticsLogger
import com.emm.justchill.core.testing.cloudSnapshotTakenAt
import com.emm.justchill.core.testing.touchedLedgerCheck
import com.emm.justchill.core.testing.untouchedLedgerCheck
import com.emm.justchill.shell.SignedInAuthRepository
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class RetryAfterAFailedCopyTest {

    private val settings = MapSettings()
    private val clock = MovableClock(MORNING)
    private val ledger = LedgerOnThePhone(clock)
    private val uploader = UploadsThatCanFail()
    private val metadata = DefaultBackupMetadataStore(settings)
    private val auth = AccountsOnThePhone()
    private val cloud = FakeCloudSnapshots()
    private val remoteWriteMutex = RemoteWriteMutex()
    private var scope: CoroutineScope = processScope()
    private var comingBack: MutableSharedFlow<Unit> = MutableSharedFlow()
    private var leaving: MutableSharedFlow<Unit> = MutableSharedFlow()
    private var orchestrator: WiredBackup = startedPhone(touchedLedgerCheck())

    @Before
    fun setUp() {
        orchestrator.acknowledgeDestination(requestCycle = false)
        ledger.save()
        comeBack()
        assertEquals(listOf(MORNING), uploader.landed)
        clock.now = NOON
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `a copy that failed is tried again on coming back although there is one of that day`() {
        failByHand(offline)

        comeBackAfter(1.minutes)

        assertEquals(listOf(MORNING, NOON + 1.minutes), uploader.landed)
        assertEquals(0, orchestrator.health.value.consecutiveFailures)
    }

    @Test
    fun `a copy that failed is tried again on leaving although there is one of that day`() {
        failByHand(offline)
        clock.now += 1.minutes

        leave()

        assertEquals(listOf(MORNING, NOON + 1.minutes), uploader.landed)
        assertEquals(0, orchestrator.health.value.consecutiveFailures)
    }

    @Test
    fun `a change saved after a failure waits until the reader leaves`() {
        failByHand(offline)
        clock.now += 1.minutes

        ledger.save()

        assertEquals(listOf(MORNING), uploader.landed)
        leave()
        assertEquals(listOf(MORNING, NOON + 1.minutes), uploader.landed)
    }

    @Test
    fun `what is saved during a retry goes in the copy of the next day`() {
        failByHand(offline)
        uploader.duringTheUpload = {
            uploader.duringTheUpload = {}
            clock.now += 1.minutes
            ledger.save()
        }

        comeBackAfter(1.minutes)
        comeBackAfter(1.minutes)

        assertEquals(listOf(MORNING, NOON + 1.minutes), uploader.landed)
        assertEquals(0, orchestrator.health.value.consecutiveFailures)
        comeBackAfter(1.days)
        assertEquals(listOf(MORNING, NOON + 1.minutes, NOON + 1.days + 3.minutes), uploader.landed)
    }

    @Test
    fun `leaving and coming back during a retry starts no other`() {
        failByHand(offline)
        uploader.duringTheUpload = {
            uploader.duringTheUpload = {}
            repeat(OPENINGS) { leaveAndComeBack() }
        }

        comeBackAfter(1.minutes)

        assertEquals(listOf(MORNING, NOON + 1.minutes), uploader.landed)
    }

    @Test
    fun `leaving and coming back many times during a retry that fails asks for one more`() {
        failByHand(offline)
        uploader.failure = offline
        uploader.duringTheUpload = {
            uploader.duringTheUpload = {}
            repeat(OPENINGS) { leaveAndComeBack() }
        }
        val triesBefore: Int = uploader.tries

        comeBackAfter(1.minutes)

        assertEquals(triesBefore + 2, uploader.tries)
    }

    @Test
    fun `an account that refuses is tried once each time the reader comes back`() {
        failByHand(refused)
        uploader.failure = refused
        val triesBefore: Int = uploader.tries

        repeat(OPENINGS) {
            ledger.save()
            comeBackAfter(1.minutes)
        }

        assertEquals(triesBefore + OPENINGS, uploader.tries)
    }

    @Test
    fun `a phone whose last try did not fail makes one automatic copy a day`() {
        repeat(OPENINGS) {
            ledger.save()
            comeBackAfter(1.minutes)
        }

        assertEquals(1, uploader.tries)
    }

    @Test
    fun `a phone with no network tries once each time it comes back and never by itself`() {
        failByHand(offline)
        uploader.failure = offline
        val triesBefore: Int = uploader.tries

        repeat(OPENINGS) { comeBackAfter(15.minutes) }

        assertEquals(triesBefore + OPENINGS, uploader.tries)
    }

    @Test
    fun `coming back on a day with no copy while one is being deleted waits for no lock`() = runBlocking {
        clock.now = NOON + 1.days
        ledger.save()
        var isWaiting: Boolean = true

        remoteWriteMutex.withLock {
            orchestrator.forgetMarkUnlessRefused(USER_ID) {
                comingBack.emit(Unit)
                isWaiting = orchestrator.isBackingUp.value
                DeleteAnswer.Refused
            }
        }

        assertFalse(isWaiting)
    }

    @Test
    fun `a failure is still tried again after the process ends`() {
        failByHand(offline)

        startAgain()
        comeBackAfter(1.minutes)

        assertEquals(listOf(MORNING, NOON + 1.minutes), uploader.landed)
    }

    @Test
    fun `a copy brought back after a failure is not sent over the copy of that day`() {
        failByHand(offline)

        orchestrator.record(USER_ID, broughtBackNow())
        ledger.save()
        comeBackAfter(1.minutes)

        assertEquals(listOf(MORNING), uploader.landed)
    }

    @Test
    fun `a copy brought back in another account is not sent over the copy of the one that failed`() {
        failByHand(offline)
        metadata.setDestinationDisclosed(OTHER_USER_ID, MORNING.toEpochMilliseconds())

        auth.signInAs(OTHER_USER_ID)
        orchestrator.record(OTHER_USER_ID, broughtBackNow())
        auth.signInAs(USER_ID)
        ledger.save()
        comeBackAfter(1.minutes)

        assertEquals(listOf(MORNING), uploader.landed)
    }

    @Test
    fun `a file brought back after a failure is not sent over the copy of that day`() {
        failByHand(offline)

        orchestrator.onLedgerReplaced()
        ledger.save()
        comeBackAfter(1.minutes)

        assertEquals(listOf(MORNING), uploader.landed)
    }

    @Test
    fun `a file brought back ends the notice of the copy that failed`() {
        failByHand(offline)

        orchestrator.onLedgerReplaced()

        assertEquals(0, orchestrator.health.value.consecutiveFailures)
    }

    @Test
    fun `a copy of another account ends the notice of the one that failed`() {
        failByHand(offline)

        auth.signInAs(OTHER_USER_ID)
        orchestrator.record(OTHER_USER_ID, broughtBackNow())
        auth.signInAs(USER_ID)

        assertEquals(0, orchestrator.health.value.consecutiveFailures)
    }

    @Test
    fun `a try that waited for a file to come back is not sent over the copy of that day`(): Unit = runBlocking {
        failByHand(offline)

        remoteWriteMutex.withLock {
            comingBack.emit(Unit)
            assertTrue(orchestrator.isBackingUp.value)
            orchestrator.onLedgerReplaced()
        }

        assertFalse(orchestrator.isBackingUp.value)
        assertEquals(listOf(MORNING), uploader.landed)
    }

    @Test
    fun `coming back while a copy is being deleted waits for no lock`() = runBlocking {
        failByHand(offline)
        var isWaiting: Boolean = true

        remoteWriteMutex.withLock {
            orchestrator.forgetMarkUnlessRefused(USER_ID) {
                comingBack.emit(Unit)
                isWaiting = orchestrator.isBackingUp.value
                DeleteAnswer.Refused
            }
        }

        assertFalse(isWaiting)
    }

    @Test
    fun `an account forgotten after a failure is not tried again`() {
        failByHand(offline)

        orchestrator.forget(USER_ID)
        orchestrator.acknowledgeDestination(requestCycle = false)
        metadata.setMark(USER_ID, BackupMark.uploadedAt(NOON.toEpochMilliseconds()))
        comeBackAfter(1.minutes)

        assertEquals(listOf(MORNING), uploader.landed)
    }

    @Test
    fun `an account with no consent is not tried again`() {
        failByHand(offline)
        settings.remove("backup_destination_disclosed_at_$USER_ID")

        comeBackAfter(1.minutes)

        assertEquals(listOf(MORNING), uploader.landed)
    }

    @Test
    fun `an untouched ledger is not sent after a failure`() {
        failByHand(offline)

        startAgain(isLedgerUntouched = untouchedLedgerCheck())
        comeBackAfter(1.minutes)

        assertEquals(listOf(MORNING), uploader.landed)
    }

    @Test
    fun `copies not decided about hold the try after a failure`() {
        failByHand(offline)
        metadata.clearMark(USER_ID)
        cloud.copies = listOf(cloudSnapshotTakenAt(NOON.toLocalDateTime(TimeZone.UTC), USER_ID))

        comeBackAfter(1.minutes)

        assertEquals(listOf(MORNING), uploader.landed)
    }

    @Test
    fun `another account does not inherit the try of the one that failed`() {
        failByHand(offline)
        metadata.setDestinationDisclosed(OTHER_USER_ID, MORNING.toEpochMilliseconds())
        metadata.setMark(OTHER_USER_ID, BackupMark.uploadedAt(NOON.toEpochMilliseconds()))

        auth.signInAs(OTHER_USER_ID)
        ledger.save()
        comeBackAfter(1.minutes)

        assertEquals(listOf(MORNING), uploader.landed)
    }

    private fun broughtBackNow(): BackupMark = BackupMark(
        snapshotTakenAt = MORNING.toEpochMilliseconds(),
        recordedAt = clock.now.toEpochMilliseconds(),
        holdsWholeLedger = false,
    )

    private fun startAgain(isLedgerUntouched: CheckUntouchedLedgerUseCase = touchedLedgerCheck()) {
        scope.cancel()
        scope = processScope()
        comingBack = MutableSharedFlow()
        leaving = MutableSharedFlow()
        orchestrator = startedPhone(isLedgerUntouched)
    }

    private fun failByHand(failure: DomainException) {
        uploader.failure = failure
        orchestrator.requestBackup(manual = true)
        assertEquals(1, orchestrator.health.value.consecutiveFailures)
        uploader.failure = null
    }

    private fun comeBackAfter(elapsed: Duration) {
        clock.now += elapsed
        comeBack()
    }

    private fun comeBack(): Unit = runBlocking { comingBack.emit(Unit) }

    private fun leave(): Unit = runBlocking { leaving.emit(Unit) }

    private fun leaveAndComeBack() {
        leave()
        comeBack()
    }

    private fun processScope(): CoroutineScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())

    private fun startedPhone(isLedgerUntouched: CheckUntouchedLedgerUseCase): WiredBackup {
        val copyDecisions = DefaultCopyDecisionStore(settings)
        return wiredBackup(
            backupRepository = ledger,
            isLedgerUntouched = isLedgerUntouched,
            uploader = uploader,
            pruner = NoOlderCopies,
            undecidedCopies = UndecidedCopies(metadata, copyDecisions, cloud),
            copyDecisions = copyDecisions,
            metadata = metadata,
            remoteWriteMutex = remoteWriteMutex,
            getSessionStatus = GetSessionStatusUseCase(auth),
            sessionBoundWork = SessionBoundWork(),
            appVersion = "1.0",
            clock = clock,
            timeZone = TimeZone.UTC,
            externalScope = scope,
            backgroundEvents = leaving,
            resumeEvents = comingBack,
            logger = NoOpDiagnosticsLogger(),
        ).also(WiredBackup::start)
    }

    private companion object {
        const val USER_ID: String = "ana"
        const val OTHER_USER_ID: String = "berta"
        const val OPENINGS: Int = 40
        val MORNING: Instant = Instant.parse("2026-12-28T09:00:00Z")
        val NOON: Instant = Instant.parse("2026-12-28T12:00:00Z")
        val offline: DomainException = DomainException.NetworkUnavailable(IllegalStateException("offline"))
        val refused: DomainException = DomainException.RemoteRejected("boom", 500, IllegalStateException("boom"))
    }
}

private class UploadsThatCanFail : BackupUploader {

    var tries: Int = 0
        private set
    var landed: List<Instant> = emptyList()
        private set
    var failure: DomainException? = null
    var duringTheUpload: () -> Unit = {}

    override suspend fun upload(userId: String, fileName: String, payload: String) {
        tries++
        duringTheUpload()
        failure?.let { refusal: DomainException -> throw refusal }
        landed += Instant.parse(payload)
    }
}

private class MovableClock(@Volatile var now: Instant) : Clock {
    override fun now(): Instant = now
}

private class LedgerOnThePhone(private val clock: MovableClock) : BackupRepository {

    private val latestChange: MutableStateFlow<Long?> = MutableStateFlow(null)

    fun save() {
        latestChange.value = clock.now.toEpochMilliseconds()
    }

    override suspend fun exportToJson(exportedAt: Long, appVersion: String): String =
        Instant.fromEpochMilliseconds(exportedAt).toString()

    override suspend fun latestLocalChangeAt(): Long? = latestChange.value

    override fun observeLatestLocalChangeAt(): Flow<Long?> = latestChange
}

private class AccountsOnThePhone : AuthRepository by SignedInAuthRepository() {

    override val sessionStatus: MutableStateFlow<SessionStatus> = MutableStateFlow(signedInAs("ana"))

    fun signInAs(userId: String) {
        sessionStatus.value = signedInAs(userId)
    }

    private fun signedInAs(userId: String): SessionStatus =
        SessionStatus.Authenticated(AuthUser(userId = userId, email = "$userId@example.com"))
}

private object NoOlderCopies : BackupPruner {
    override suspend fun prune(): BackupPruneReport =
        BackupPruneReport(kept = 1, deleted = 0, failedDeletes = emptyList())
}

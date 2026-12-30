package com.emm.justchill.core.domain.shared.backup.cloud

import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.auth.SignOutResult
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.RestoreOutcome
import com.emm.justchill.core.domain.shared.backup.RestoredLedger
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger
import com.emm.justchill.core.domain.shared.backup.preview.debt
import com.emm.justchill.core.domain.shared.backup.preview.limitFrom
import com.emm.justchill.core.domain.shared.backup.preview.movement
import com.emm.justchill.core.domain.shared.backup.preview.newInstall
import com.emm.justchill.core.domain.shared.backup.preview.twoSeeds
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.Transaction
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZoneContext
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class RestoreCloudSnapshotUseCaseTest {

    private val phone = FakeSnapshotStore(newInstall.copy(transactions = listOf(movement("only-on-phone"))))
    private val session = FakeSession(SessionStatus.Authenticated(ANA))
    private val mutex = RemoteWriteMutex()
    private val marks: MutableMap<String, BackupMark> = mutableMapOf()
    private val previewRestore =
        PreviewRestoreUseCase(phone, twoSeeds, TimeZoneContext.System.get("America/Lima"), Dispatchers.Unconfined)
    private val restoreCloudSnapshot = RestoreCloudSnapshotUseCase(
        remoteWriteMutex = mutex,
        authRepository = session,
        previewRestore = previewRestore,
        snapshotStore = phone,
        backupMarkRecorder = { userId: String, mark: BackupMark -> marks[userId] = mark },
    )

    @Test
    fun `a confirmed snapshot replaces the ledger`() = runTest {
        val outcome: RestoreOutcome = restoreCloudSnapshot(SNAPSHOT, confirmed = preview(SNAPSHOT))

        assertEquals(RestoreOutcome.Restored(STATS), outcome)
        assertEquals(SNAPSHOT.datedSnapshot.content, phone.ledger)
    }

    @Test
    fun `a snapshot that replaced everything leaves the phone backed up`() = runTest {
        restoreCloudSnapshot(SNAPSHOT, confirmed = preview(SNAPSHOT))

        assertEquals(mapOf(ANA.userId to BackupMark(TAKEN_AT, RESTORED_AT, holdsWholeLedger = true)), marks)
    }

    @Test
    fun `a snapshot that left debts of the phone alone does not hold the whole ledger`() = runTest {
        phone.ledger = phone.ledger.copy(loans = listOf(debt("owed", LoanDirection.Borrowed)))
        val older: VerifiedCloudSnapshot = snapshotOf(COPY.copy(loanDirections = setOf(LoanDirection.Lent)))

        restoreCloudSnapshot(older, confirmed = preview(older))

        assertEquals(BackupMark(TAKEN_AT, RESTORED_AT, holdsWholeLedger = false), marks[ANA.userId])
    }

    @Test
    fun `a snapshot that left the limit of the phone alone does not hold the whole ledger`() = runTest {
        phone.ledger = phone.ledger.copy(monthlyLimits = listOf(limitFrom(Month.MAY)))
        val older: VerifiedCloudSnapshot = snapshotOf(COPY.copy(monthlyLimits = null))

        restoreCloudSnapshot(older, confirmed = preview(older))

        assertEquals(BackupMark(TAKEN_AT, RESTORED_AT, holdsWholeLedger = false), marks[ANA.userId])
    }

    @Test
    fun `an older snapshot over a phone with nothing to leave alone holds the whole ledger`() = runTest {
        val older: VerifiedCloudSnapshot =
            snapshotOf(COPY.copy(loanDirections = emptySet(), monthlyLimits = null))

        restoreCloudSnapshot(older, confirmed = preview(older))

        assertEquals(BackupMark(TAKEN_AT, RESTORED_AT, holdsWholeLedger = true), marks[ANA.userId])
    }

    @Test
    fun `a movement saved after the reader confirmed asks again`() = runTest {
        val confirmed: PreviewedLedger = preview(SNAPSHOT)
        phone.ledger = phone.ledger.copy(transactions = phone.ledger.transactions + movement("just-saved"))
        val before: LocalSnapshot = phone.ledger

        val outcome: RestoreOutcome = restoreCloudSnapshot(SNAPSHOT, confirmed)

        assertEquals(2, assertIs<RestoreOutcome.PhoneChanged>(outcome).phone.preview.onlyOnPhone.movements)
        assertEquals(before, phone.ledger)
        assertEquals(emptyMap(), marks)
    }

    @Test
    fun `an amount edited after the reader confirmed asks again`() = runTest {
        val confirmed: PreviewedLedger = preview(SNAPSHOT)
        val edited: LocalSnapshot =
            phone.ledger.copy(transactions = phone.ledger.transactions.map { it.copy(amount = Money(990L)) })
        phone.ledger = edited

        val outcome: RestoreOutcome = restoreCloudSnapshot(SNAPSHOT, confirmed)

        assertEquals(confirmed.preview, assertIs<RestoreOutcome.PhoneChanged>(outcome).phone.preview)
        assertEquals(edited, phone.ledger)
        assertEquals(emptyMap(), marks)
    }

    @Test
    fun `a movement saved as the snapshot lands asks again`() = runTest {
        val confirmed: PreviewedLedger = preview(SNAPSHOT)
        phone.savedJustBefore = movement("just-saved")

        val outcome: RestoreOutcome = restoreCloudSnapshot(SNAPSHOT, confirmed)

        assertEquals(2, assertIs<RestoreOutcome.PhoneChanged>(outcome).phone.preview.onlyOnPhone.movements)
        assertEquals(emptyMap(), marks)
    }

    @Test
    fun `nobody signed in is asked to sign in`() = runTest {
        session.sessionStatus.value = SessionStatus.NotAuthenticated

        assertRefusedWithoutAWrite<DomainException.Unauthorized>()
    }

    @Test
    fun `a snapshot of another account is refused`() = runTest {
        session.sessionStatus.value = SessionStatus.Authenticated(AuthUser("beto", "beto@example.com"))

        assertRefusedWithoutAWrite<DomainException.Unauthorized>()
    }

    @Test
    fun `a session that never loads is a failure of the connection`() = runTest {
        session.sessionStatus.value = SessionStatus.Initializing

        assertRefusedWithoutAWrite<DomainException.NetworkUnavailable>()
    }

    @Test
    fun `an upload that never ends leaves the phone as it was`() = runTest {
        val upload: Job = launch { mutex.withLock { CompletableDeferred<Unit>().await() } }
        runCurrent()

        assertRefusedWithoutAWrite<DomainException.Busy>()

        upload.cancelAndJoin()
    }

    @Test
    fun `a restore waits for the upload that was running`() = runTest {
        val confirmed: PreviewedLedger = preview(SNAPSHOT)
        val uploading: CompletableDeferred<Unit> = CompletableDeferred()
        launch { mutex.withLock { uploading.await() } }
        runCurrent()
        val restore: Job = launch { restoreCloudSnapshot(SNAPSHOT, confirmed) }
        runCurrent()
        assertEquals(emptyMap(), marks)

        uploading.complete(Unit)
        restore.join()

        assertEquals(SNAPSHOT.datedSnapshot.content, phone.ledger)
    }

    @Test
    fun `an account that changed while the restore waited is refused`() = runTest {
        val before: LocalSnapshot = phone.ledger
        val confirmed: PreviewedLedger = preview(SNAPSHOT)
        val uploading: CompletableDeferred<Unit> = CompletableDeferred()
        launch { mutex.withLock { uploading.await() } }
        runCurrent()
        val restore: Deferred<Result<RestoreOutcome>> =
            async { runCatching { restoreCloudSnapshot(SNAPSHOT, confirmed) } }
        runCurrent()

        session.sessionStatus.value = SessionStatus.Authenticated(AuthUser("beto", "beto@example.com"))
        uploading.complete(Unit)

        assertIs<DomainException.Unauthorized>(restore.await().exceptionOrNull())
        assertEquals(before, phone.ledger)
    }

    @Test
    fun `an upload that starts in the middle waits for the mark`() = runTest {
        val marksSeenByTheUpload: MutableList<BackupMark?> = mutableListOf()
        val confirmed: PreviewedLedger = preview(SNAPSHOT)
        phone.reachedTheDatabase = CompletableDeferred()
        launch { restoreCloudSnapshot(SNAPSHOT, confirmed) }
        runCurrent()
        val upload: Job = launch { mutex.withLock { marksSeenByTheUpload += marks[ANA.userId] } }
        runCurrent()

        phone.reachedTheDatabase.complete(Unit)
        upload.join()

        assertEquals(
            listOf<BackupMark?>(BackupMark(TAKEN_AT, RESTORED_AT, holdsWholeLedger = true)),
            marksSeenByTheUpload,
        )
    }

    @Test
    fun `a cancel before the lock is taken writes nothing`() = runTest {
        val before: LocalSnapshot = phone.ledger
        val confirmed: PreviewedLedger = preview(SNAPSHOT)
        val uploading: CompletableDeferred<Unit> = CompletableDeferred()
        launch { mutex.withLock { uploading.await() } }
        runCurrent()
        val restore: Job = launch { restoreCloudSnapshot(SNAPSHOT, confirmed) }
        runCurrent()

        restore.cancelAndJoin()
        uploading.complete(Unit)

        assertEquals(before, phone.ledger)
    }

    @Test
    fun `a cancel while the ledger is replaced still records what came back`() = runTest {
        val confirmed: PreviewedLedger = preview(SNAPSHOT)
        phone.reachedTheDatabase = CompletableDeferred()
        val restore: Job = launch { restoreCloudSnapshot(SNAPSHOT, confirmed) }
        runCurrent()

        restore.cancel()
        phone.reachedTheDatabase.complete(Unit)
        restore.join()

        assertEquals(SNAPSHOT.datedSnapshot.content, phone.ledger)
        assertEquals(setOf(ANA.userId), marks.keys)
    }

    @Test
    fun `signing out while the ledger is replaced records it for the account it came from`() = runTest {
        val confirmed: PreviewedLedger = preview(SNAPSHOT)
        phone.reachedTheDatabase = CompletableDeferred()
        val restore: Job = launch { restoreCloudSnapshot(SNAPSHOT, confirmed) }
        runCurrent()

        session.sessionStatus.value = SessionStatus.NotAuthenticated
        phone.reachedTheDatabase.complete(Unit)
        restore.join()

        assertEquals(setOf(ANA.userId), marks.keys)
    }

    @Test
    fun `a replacement that fails records nothing`() = runTest {
        val confirmed: PreviewedLedger = preview(SNAPSHOT)
        phone.failure = DomainException.DatabaseError(IllegalStateException("disk full"), isDefect = false)

        assertFailsWith<DomainException.DatabaseError> { restoreCloudSnapshot(SNAPSHOT, confirmed) }

        assertTrue(marks.isEmpty())
    }

    private suspend fun preview(snapshot: VerifiedCloudSnapshot): PreviewedLedger =
        previewRestore(snapshot.datedSnapshot)

    private suspend inline fun <reified T : DomainException> assertRefusedWithoutAWrite() {
        val before: LocalSnapshot = phone.ledger
        val confirmed: PreviewedLedger = preview(SNAPSHOT)
        assertFailsWith<T> { restoreCloudSnapshot(SNAPSHOT, confirmed) }
        assertEquals(before, phone.ledger)
        assertTrue(marks.isEmpty())
    }
}

private class FakeSnapshotStore(var ledger: LocalSnapshot) : SnapshotStore {

    var reachedTheDatabase: CompletableDeferred<Unit> = CompletableDeferred(Unit)
    var savedJustBefore: Transaction? = null
    var failure: DomainException? = null

    override suspend fun export(): LocalSnapshot = ledger

    override suspend fun restore(snapshot: LocalSnapshot, replacing: LocalSnapshot): RestoredLedger? {
        reachedTheDatabase.await()
        savedJustBefore?.let { saved: Transaction -> ledger = ledger.copy(transactions = ledger.transactions + saved) }
        if (ledger != replacing) return null
        failure?.let { refusal: DomainException -> throw refusal }
        ledger = snapshot
        return RestoredLedger(STATS, stampedAt = RESTORED_AT)
    }

    override suspend fun latestLocalChangeAt(): Long? = null

    override fun observeLatestLocalChangeAt(): Flow<Long?> = emptyFlow()
}

private class FakeSession(status: SessionStatus) : AuthRepository {

    override val sessionStatus: MutableStateFlow<SessionStatus> = MutableStateFlow(status)

    override suspend fun signIn(email: String, password: String): AuthUser = ANA

    override suspend fun signUp(email: String, password: String): AuthUser = ANA

    override suspend fun signOut(): SignOutResult = SignOutResult.Revoked

    override suspend fun signInWithGoogle(idToken: String, rawNonce: String): AuthUser = ANA

    override suspend fun deleteAccount() = Unit

    override suspend fun resendConfirmationEmail(email: String) = Unit
}

private val ANA = AuthUser(userId = "ana", email = "ana@example.com")
private val SNAPSHOT_MOMENT: Instant = Instant.parse("2026-12-20T15:00:00Z")
private val TAKEN_AT: Long = SNAPSHOT_MOMENT.toEpochMilliseconds()
private val RESTORED_AT: Long = Instant.parse("2026-12-28T15:00:00Z").toEpochMilliseconds()
private val STATS = ImportStats(
    accounts = 1,
    categories = 2,
    transactions = 1,
    recurring = 0,
    loans = 0,
    loanPayments = 0,
    monthlyLimits = 0,
)
private val COPY: LocalSnapshot = newInstall.copy(transactions = listOf(movement("in-the-copy")))
private val SNAPSHOT: VerifiedCloudSnapshot = snapshotOf(COPY)

private fun snapshotOf(content: LocalSnapshot): VerifiedCloudSnapshot = VerifiedCloudSnapshot(
    source = CloudSnapshot(
        userId = ANA.userId,
        fileName = "backup-v6-2026-12-20T15-00-00Z.json",
        takenAt = SNAPSHOT_MOMENT,
        takenAtLocalTime = LocalDateTime(2026, Month.DECEMBER, 20, 10, 0),
    ),
    datedSnapshot = DatedSnapshot(SNAPSHOT_MOMENT, content, unreadRows = 0),
)

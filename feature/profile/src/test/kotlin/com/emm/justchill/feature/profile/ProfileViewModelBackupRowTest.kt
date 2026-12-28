package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.DeleteUserAccountUseCase
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.auth.SignOutResult
import com.emm.justchill.core.domain.auth.SignOutUseCase
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupStaleness
import com.emm.justchill.core.domain.shared.backup.BackupVerifier
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.GetBackupStalenessUseCase
import com.emm.justchill.core.domain.shared.backup.ImportDataUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.touchedLedgerCheck
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class ProfileViewModelBackupRowTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val latestLocalChangeFlow: MutableStateFlow<Long?> = MutableStateFlow(null)
    private val backupRepository: BackupRepository = mockk(relaxed = true) {
        every { observeLatestLocalChangeAt() } returns latestLocalChangeFlow
        coEvery { latestLocalChangeAt() } coAnswers { latestLocalChangeFlow.value }
    }
    private val importData: ImportDataUseCase = mockk(relaxed = true)
    private val signOut: SignOutUseCase = mockk(relaxed = true)
    private val deleteUserAccount: DeleteUserAccountUseCase = mockk(relaxed = true)

    private val backingUpFlow: MutableStateFlow<Boolean> = MutableStateFlow(false)
    private val backupEvents: MutableSharedFlow<BackupEvent> = MutableSharedFlow<BackupEvent>(extraBufferCapacity = 4)
    private val healthFlow: MutableStateFlow<BackupHealth> = MutableStateFlow(BackupHealth.None)
    private val backupController: BackupController = mockk(relaxed = true) {
        every { isBackingUp } returns backingUpFlow
        every { events } returns backupEvents
        every { health } returns healthFlow
    }

    private val backupVerifier: BackupVerifier = mockk()

    private val getBackupStaleness: GetBackupStalenessUseCase = mockk()
    private val logger: DiagnosticsLogger = mockk(relaxed = true)
    private val categoryRepository: CategoryRepository = mockk {
        every { all() } returns flowOf(emptyList())
    }
    private val localExportHistory: ExportHistory = mockk(relaxed = true) {
        every { daysSinceLastExport(any()) } returns null
    }
    private val todayDates: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, 8, 28))
    private val todayFlow = FakeTodayFlow(todayDates)

    private val sessionFlow: MutableSharedFlow<SessionStatus> = MutableSharedFlow<SessionStatus>(replay = 1)
    private val getSessionStatus: GetSessionStatusUseCase = mockk(relaxed = true)

    private val fixedClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-08-11T15:04:05Z")
    }

    private fun buildViewModel(
        getBackupStaleness: GetBackupStalenessUseCase = this.getBackupStaleness,
        isCloudBackupAvailable: Boolean = false,
    ): ProfileViewModel {
        every { getSessionStatus.invoke() } returns sessionFlow
        return ProfileViewModel(
            backupRepository = backupRepository,
            importData = importData,
            signOut = signOut,
            deleteUserAccount = deleteUserAccount,
            backupController = backupController,
            backupVerifier = backupVerifier,
            getBackupStaleness = getBackupStaleness,
            logger = logger,
            categoryRepository = categoryRepository,
            accountRepository = ReadOnlyAccountRepository(),
            localExportHistory = localExportHistory,
            todayFlow = todayFlow,
            getSessionStatus = getSessionStatus,
            backupAvailability = FakeBackupAvailability(isAvailable = isCloudBackupAvailable),
            exportTransactionsCsv = mockk(),
            themeSetting = HeldTheme(),
            appVersion = "1.0.0",
            clock = fixedClock,
        )
    }

    @Test
    fun `before anything is observed the row does not claim a healthy backup`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals(BackupRowUi.NeedsAccount, vm.state.value.backupRow)
    }

    @Test
    fun `a signed-out device is NeedsAccount, not Never`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        sessionFlow.emit(SessionStatus.NotAuthenticated)
        advanceUntilIdle()

        assertEquals(BackupRowUi.NeedsAccount, vm.state.value.backupRow)
        coVerify(exactly = 0) { getBackupStaleness(any()) }
    }

    @Test
    fun `a stored account is never asked to sign in while its backup row resolves`() = runTest(testDispatcher) {
        healthFlow.value = health(snapshotTakenAt = null, consecutiveFailures = 0, lastFailureReason = null)
        val vm: ProfileViewModel = buildViewModel(isCloudBackupAvailable = true)
        val titles: MutableList<String> = mutableListOf()
        val recordedTitles: Flow<String> = vm.state.map { it.backupText.title }.distinctUntilChanged()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { recordedTitles.toList(titles) }

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        advanceUntilIdle()

        assertEquals(
            listOf(
                "Viendo cómo está tu copia…",
                "No tenemos registro de una copia",
            ),
            titles,
        )
    }

    @Test
    fun `a signed-in device with no snapshot is Never`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = health(null, consecutiveFailures = 0, lastFailureReason = null)
        advanceUntilIdle()

        assertEquals(BackupRowUi.Never, vm.state.value.backupRow)
        coVerify(exactly = 0) { getBackupStaleness(any()) }
    }

    @Test
    fun `a running cycle wins over every branch below it`() = runTest(testDispatcher) {
        coEvery { getBackupStaleness(any()) } returns BackupStaleness(daysSinceLastBackup = 9, isStale = true)
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = health(LAST_BACKUP_AT, consecutiveFailures = 2, BackupFailureReason.Network)
        backingUpFlow.value = true
        advanceUntilIdle()

        assertEquals(BackupRowUi.BackingUp, vm.state.value.backupRow)
    }

    @Test
    fun `a fresh snapshot with no failures is UpToDate, carrying the day count`() = runTest(testDispatcher) {
        coEvery { getBackupStaleness(BackupMark.uploadedAt(LAST_BACKUP_AT)) } returns
            BackupStaleness(daysSinceLastBackup = 0, isStale = false)
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = health(LAST_BACKUP_AT, consecutiveFailures = 0, lastFailureReason = null)
        advanceUntilIdle()

        assertEquals(BackupRowUi.UpToDate(0), vm.state.value.backupRow)
    }

    @Test
    fun `the staleness answer is what turns an old snapshot into a warning`() = runTest(testDispatcher) {
        coEvery { getBackupStaleness(BackupMark.uploadedAt(LAST_BACKUP_AT)) } returns
            BackupStaleness(daysSinceLastBackup = 7, isStale = true)
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = health(LAST_BACKUP_AT, consecutiveFailures = 0, lastFailureReason = null)
        advanceUntilIdle()

        assertEquals(BackupRowUi.Stale(7), vm.state.value.backupRow)
    }

    @Test
    fun `an old snapshot the use case does not call stale stays UpToDate`() = runTest(testDispatcher) {
        coEvery { getBackupStaleness(BackupMark.uploadedAt(LAST_BACKUP_AT)) } returns
            BackupStaleness(daysSinceLastBackup = 7, isStale = false)
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = health(LAST_BACKUP_AT, consecutiveFailures = 0, lastFailureReason = null)
        advanceUntilIdle()

        assertEquals(BackupRowUi.UpToDate(7), vm.state.value.backupRow)
    }

    @Test
    fun `a failure streak wins over the age, and carries the reason`() = runTest(testDispatcher) {
        coEvery { getBackupStaleness(any()) } returns BackupStaleness(daysSinceLastBackup = 1, isStale = false)
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = health(LAST_BACKUP_AT, consecutiveFailures = 1, BackupFailureReason.Network)
        advanceUntilIdle()

        assertEquals(
            BackupRowUi.Failed(BackupFailureReason.Network, LastSnapshot.DaysAgo(days = 1, isStale = false)),
            vm.state.value.backupRow,
        )
    }

    @Test
    fun `five failures with an unresolvable reason still warn`() = runTest(testDispatcher) {
        coEvery { getBackupStaleness(any()) } returns BackupStaleness(daysSinceLastBackup = 0, isStale = false)
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = health(LAST_BACKUP_AT, consecutiveFailures = 5, lastFailureReason = null)
        advanceUntilIdle()

        assertEquals(
            BackupRowUi.Failed(null, LastSnapshot.DaysAgo(days = 0, isStale = false)),
            vm.state.value.backupRow,
        )
    }

    @Test
    fun `a database failure while reading staleness does not kill the screen`() = runTest(testDispatcher) {
        coEvery { getBackupStaleness(any()) } throws
            DomainException.DatabaseError(RuntimeException("disk I/O error"))
        coEvery { signOut.invoke() } returns SignOutResult.Revoked
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = health(LAST_BACKUP_AT, consecutiveFailures = 0, lastFailureReason = null)
        advanceUntilIdle()

        assertEquals(BackupRowUi.Unreadable, vm.state.value.backupRow)
        verify { logger.warn(any(), any()) }

        vm.onIntent(ProfileIntent.SignOut)
        advanceUntilIdle()
        coVerify(exactly = 1) { signOut.invoke() }
    }

    @Test
    fun `a failure does not hide a snapshot taken today`() = runTest(testDispatcher) {
        coEvery { getBackupStaleness(BackupMark.uploadedAt(LAST_BACKUP_AT)) } returns
            BackupStaleness(daysSinceLastBackup = 0, isStale = false)
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = health(LAST_BACKUP_AT, consecutiveFailures = 1, BackupFailureReason.Network)
        advanceUntilIdle()

        val row: BackupRowUi = vm.state.value.backupRow
        assertIs<BackupRowUi.Failed>(row)
        assertEquals(
            LastSnapshot.DaysAgo(days = 0, isStale = false),
            row.lastSnapshot,
            "The row must still be able to say the backup is from today.",
        )
        assertEquals("Tu última copia es de hoy. Revisa tu internet y vuelve a intentar.", row.toText().detail)
        assertEquals(BackupRowSeverity.Warning, row.severity())
    }

    @Test
    fun `failing with no snapshot on record does not read as a stale backup`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = health(
            snapshotTakenAt = null,
            consecutiveFailures = 1,
            lastFailureReason = BackupFailureReason.Network,
        )
        advanceUntilIdle()

        val row: BackupRowUi = vm.state.value.backupRow
        assertEquals(BackupRowUi.Failed(BackupFailureReason.Network, LastSnapshot.None), row)
        assertEquals(
            "No tenemos registro de otra copia. Revisa tu internet y vuelve a intentar.",
            row.toText().detail,
        )
        coVerify(exactly = 0) { getBackupStaleness(any()) }
    }

    @Test
    fun `a signed-out user is never told a backup is running`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.NotAuthenticated)
        backingUpFlow.value = true
        advanceUntilIdle()

        assertEquals(BackupRowUi.NeedsAccount, vm.state.value.backupRow)
    }

    @Test
    fun `a non-domain throwable while reading staleness is contained too`() = runTest(testDispatcher) {
        coEvery { getBackupStaleness(any()) } throws IllegalStateException("watermark out of range")
        coEvery { signOut.invoke() } returns SignOutResult.Revoked
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = health(LAST_BACKUP_AT, consecutiveFailures = 0, lastFailureReason = null)
        advanceUntilIdle()

        assertEquals(BackupRowUi.Unreadable, vm.state.value.backupRow)
        verify { logger.warn(any(), any()) }

        vm.onIntent(ProfileIntent.SignOut)
        advanceUntilIdle()
        coVerify(exactly = 1) { signOut.invoke() }
    }

    @Test
    fun `a failing device whose staleness read throws keeps the failure`() = runTest(testDispatcher) {
        coEvery { getBackupStaleness(any()) } throws IllegalStateException("watermark out of range")
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = health(LAST_BACKUP_AT, consecutiveFailures = 5, BackupFailureReason.Unauthorized)
        advanceUntilIdle()

        val row: BackupRowUi = vm.state.value.backupRow
        assertEquals(BackupRowUi.Failed(BackupFailureReason.Unauthorized, LastSnapshot.AgeUnknown), row)
        assertEquals("Cierra sesión y vuelve a entrar.", row.toText().detail)
        verify { logger.warn(any(), any()) }
    }

    @Test
    fun `a stale snapshot under a failure streak escalates and names the action`() = runTest(testDispatcher) {
        coEvery { getBackupStaleness(BackupMark.uploadedAt(LAST_BACKUP_AT)) } returns
            BackupStaleness(daysSinceLastBackup = 30, isStale = true)
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = health(LAST_BACKUP_AT, consecutiveFailures = 12, BackupFailureReason.Unauthorized)
        advanceUntilIdle()

        val row: BackupRowUi = vm.state.value.backupRow
        assertEquals(
            BackupRowUi.Failed(BackupFailureReason.Unauthorized, LastSnapshot.DaysAgo(days = 30, isStale = true)),
            row,
        )
        assertEquals(
            "Tu última copia es de hace 30 días. Cierra sesión y vuelve a entrar.",
            row.toText().detail,
        )
        assertEquals(BackupRowSeverity.Danger, row.severity())
    }

    @Test
    fun `a signed-in device whose destination was never disclosed asks before anything else`() =
        runTest(testDispatcher) {
            val vm: ProfileViewModel = buildViewModel()

            sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
            healthFlow.value = BackupHealth(
                BackupMark.uploadedAt(LAST_BACKUP_AT),
                0,
                null,
                canUploadToDestination = false,
            )
            advanceUntilIdle()

            assertEquals(BackupRowUi.DisclosurePending, vm.state.value.backupRow)
            coVerify(exactly = 0) { getBackupStaleness(any()) }
        }

    @Test
    fun `a pending disclosure outranks a running cycle`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = BackupHealth(BackupMark.uploadedAt(LAST_BACKUP_AT), 0, null, canUploadToDestination = false)
        backingUpFlow.value = true
        advanceUntilIdle()

        assertEquals(BackupRowUi.DisclosurePending, vm.state.value.backupRow)
    }

    @Test
    fun `a signed-out device is still NeedsAccount, never a disclosure it has nobody to make to`() =
        runTest(testDispatcher) {
            val vm: ProfileViewModel = buildViewModel()

            sessionFlow.emit(SessionStatus.NotAuthenticated)
            healthFlow.value = BackupHealth(null, 0, null, canUploadToDestination = false)
            advanceUntilIdle()

            assertEquals(BackupRowUi.NeedsAccount, vm.state.value.backupRow)
        }

    @Test
    fun `acknowledging while idle writes the flag and requests the cycle`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = BackupHealth(BackupMark.uploadedAt(LAST_BACKUP_AT), 0, null, canUploadToDestination = false)
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.AcknowledgeBackupDestination)
        advanceUntilIdle()

        verify(exactly = 1) { backupController.acknowledgeDestination(requestCycle = true) }
    }

    @Test
    fun `acknowledging during a non-idle op writes the flag and requests no cycle`() = runTest(testDispatcher) {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        coEvery { backupRepository.exportToJson(any(), any()) } coAnswers {
            gate.await()
            ""
        }

        val vm: ProfileViewModel = buildViewModel()
        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        healthFlow.value = BackupHealth(BackupMark.uploadedAt(LAST_BACKUP_AT), 0, null, canUploadToDestination = false)
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()
        assertEquals(ProfileOp.Exporting, vm.state.value.op)

        vm.onIntent(ProfileIntent.AcknowledgeBackupDestination)
        advanceUntilIdle()

        verify(exactly = 1) { backupController.acknowledgeDestination(requestCycle = false) }
        verify(exactly = 0) { backupController.requestBackup(any<Boolean>()) }

        gate.cancel()
    }

    @Test
    fun `tapping Respaldar ahora while the disclosure is pending says so instead of doing nothing`() =
        runTest(testDispatcher) {
            val vm: ProfileViewModel = buildViewModel()

            sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
            healthFlow.value = BackupHealth(
                BackupMark.uploadedAt(LAST_BACKUP_AT),
                0,
                null,
                canUploadToDestination = false,
            )
            advanceUntilIdle()

            val effects: MutableList<ProfileEffect> = mutableListOf()
            val job: Job = launch { vm.effect.collect { effects.add(it) } }
            advanceUntilIdle()

            vm.onIntent(ProfileIntent.BackUpNow)
            advanceUntilIdle()

            assertTrue(
                effects.any { it is ProfileEffect.Notify && it.message == ProfileMessage.BackupNeedsDisclosure },
                "Expected BackupNeedsDisclosure notify not found in $effects",
            )
            verify(exactly = 0) { backupController.requestBackup(any<Boolean>()) }

            job.cancel()
        }

    @Test
    fun `a movement saved after the last backup turns an old row stale without any other emission`() =
        runTest(testDispatcher) {
            val lastBackupAt: Long = (fixedClock.now() - 5.days).toEpochMilliseconds()
            val stalenessReadingTheStore = GetBackupStalenessUseCase(
                backupRepository,
                touchedLedgerCheck(),
                fixedClock,
                TimeZone.UTC,
            )
            latestLocalChangeFlow.value = lastBackupAt
            healthFlow.value = health(lastBackupAt, consecutiveFailures = 0, lastFailureReason = null)
            val vm: ProfileViewModel = buildViewModel(getBackupStaleness = stalenessReadingTheStore)
            val rows: MutableList<BackupRowUi> = mutableListOf()
            val recordedRows: Flow<BackupRowUi> = vm.state.map { it.backupRow }.distinctUntilChanged()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { recordedRows.toList(rows) }

            sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
            advanceUntilIdle()
            assertEquals(BackupRowUi.UpToDate(5), rows.last())

            latestLocalChangeFlow.value = lastBackupAt + 1
            advanceUntilIdle()

            assertEquals(listOf(BackupRowUi.NeedsAccount, BackupRowUi.UpToDate(5), BackupRowUi.Stale(5)), rows)
        }

    @Test
    fun `crossing midnight on one today subscription ages both the row and the last export`() =
        runTest(testDispatcher) {
            var clockNow: Instant = fixedClock.now()
            val movingClock: Clock = object : Clock {
                override fun now(): Instant = clockNow
            }
            val lastBackupAt: Long = (clockNow - 3.days).toEpochMilliseconds()
            val stalenessReadingTheClock = GetBackupStalenessUseCase(
                backupRepository,
                touchedLedgerCheck(),
                movingClock,
                TimeZone.UTC,
            )
            todayDates.value = LocalDate(2026, 8, 11)
            every { localExportHistory.daysSinceLastExport(LocalDate(2026, 8, 11)) } returns 2
            every { localExportHistory.daysSinceLastExport(LocalDate(2026, 8, 12)) } returns 3
            latestLocalChangeFlow.value = lastBackupAt + 1
            healthFlow.value = health(lastBackupAt, consecutiveFailures = 0, lastFailureReason = null)
            val vm: ProfileViewModel = buildViewModel(getBackupStaleness = stalenessReadingTheClock)
            val rows: MutableList<BackupRowUi> = mutableListOf()
            val exports: MutableList<LastExportUi> = mutableListOf()
            val recordedRows: Flow<BackupRowUi> = vm.state.map { it.backupRow }.distinctUntilChanged()
            val recordedExports: Flow<LastExportUi> = vm.state.map { it.lastExport }.distinctUntilChanged()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { recordedRows.toList(rows) }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { recordedExports.toList(exports) }

            sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
            advanceUntilIdle()
            assertEquals(1, todayDates.subscriptionCount.value)

            clockNow += 1.days
            todayDates.value = LocalDate(2026, 8, 12)
            advanceUntilIdle()

            assertEquals(listOf(BackupRowUi.NeedsAccount, BackupRowUi.UpToDate(3), BackupRowUi.Stale(4)), rows)
            assertEquals(listOf<LastExportUi>(LastExportUi.DaysAgo(2), LastExportUi.DaysAgo(3)), exports)
        }

    @Test
    fun `a failing local-change observation still lets session and health resolve the row`() = runTest(testDispatcher) {
        every { backupRepository.observeLatestLocalChangeAt() } returns
            flow { throw DomainException.DatabaseError(RuntimeException("disk I/O error")) }
        coEvery { getBackupStaleness(BackupMark.uploadedAt(LAST_BACKUP_AT)) } returns
            BackupStaleness(daysSinceLastBackup = 0, isStale = false)
        healthFlow.value = health(LAST_BACKUP_AT, consecutiveFailures = 0, lastFailureReason = null)
        val vm: ProfileViewModel = buildViewModel()
        val rows: MutableList<BackupRowUi> = mutableListOf()
        val recordedRows: Flow<BackupRowUi> = vm.state.map { it.backupRow }.distinctUntilChanged()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { recordedRows.toList(rows) }
        advanceUntilIdle()

        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid", email = "a@b.com")))
        advanceUntilIdle()
        healthFlow.value = health(LAST_BACKUP_AT, consecutiveFailures = 1, BackupFailureReason.Network)
        advanceUntilIdle()

        assertEquals(
            listOf(
                BackupRowUi.NeedsAccount,
                BackupRowUi.UpToDate(0),
                BackupRowUi.Failed(BackupFailureReason.Network, LastSnapshot.DaysAgo(days = 0, isStale = false)),
            ),
            rows,
        )
        verify { logger.warn(any(), any()) }
    }

    private fun health(snapshotTakenAt: Long?, consecutiveFailures: Int, lastFailureReason: BackupFailureReason?) =
        BackupHealth(
            snapshotTakenAt?.let(BackupMark::uploadedAt),
            consecutiveFailures,
            lastFailureReason,
            canUploadToDestination = true,
        )

    private companion object {
        const val LAST_BACKUP_AT: Long = 1_785_856_445_000L
    }
}

package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.DeleteUserAccountUseCase
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.auth.SignOutResult
import com.emm.justchill.core.domain.auth.SignOutUseCase
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupRowCounts
import com.emm.justchill.core.domain.shared.backup.BackupStaleness
import com.emm.justchill.core.domain.shared.backup.BackupVerification
import com.emm.justchill.core.domain.shared.backup.BackupVerifier
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.GetBackupStalenessUseCase
import com.emm.justchill.core.domain.shared.backup.ImportDataUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import io.mockk.CapturingSlot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class ProfileViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val backupRepository: BackupRepository = mockk {
        every { observeLatestLocalChangeAt() } returns flowOf(null)
    }
    private val importData: ImportDataUseCase = mockk(relaxed = true)
    private val signOut: SignOutUseCase = mockk(relaxed = true)
    private val deleteUserAccount: DeleteUserAccountUseCase = mockk(relaxed = true)

    private val backingUpFlow: MutableStateFlow<Boolean> = MutableStateFlow(false)
    private val backupEvents: MutableSharedFlow<BackupEvent> = MutableSharedFlow<BackupEvent>(extraBufferCapacity = 4)

    private val disclosedHealthFlow: MutableStateFlow<BackupHealth> = MutableStateFlow(
        BackupHealth.None.copy(canUploadToDestination = true),
    )
    private val backupController: BackupController = mockk(relaxed = true) {
        every { isBackingUp } returns backingUpFlow
        every { events } returns backupEvents
        every { health } returns disclosedHealthFlow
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

    private val today: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, 8, 28))
    private val todayFlow = FakeTodayFlow(today)

    private val sessionFlow: MutableSharedFlow<SessionStatus> = MutableSharedFlow<SessionStatus>(replay = 1)
    private val getSessionStatus: GetSessionStatusUseCase = mockk(relaxed = true)

    private val fixedNow: Instant = Instant.parse("2026-08-11T15:04:05Z")
    private val fixedClock: Clock = object : Clock {
        override fun now(): Instant = fixedNow
    }

    private fun buildViewModel(
        backupAvailability: BackupAvailability = FakeBackupAvailability(isAvailable = false),
        themeSetting: ThemeSetting = HeldTheme(),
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
            backupAvailability = backupAvailability,
            exportTransactionsCsv = mockk(),
            themeSetting = themeSetting,
            appVersion = "1.0.0",
            clock = fixedClock,
        )
    }

    @Test
    fun `the cloud backup rows open when the snapshot backup is available`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel(backupAvailability = FakeBackupAvailability(isAvailable = true))

        assertTrue(vm.state.value.isCloudBackupAvailable)
    }

    @Test
    fun `the cloud backup rows stay closed when the snapshot backup is unavailable`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel(backupAvailability = FakeBackupAvailability(isAvailable = false))

        assertFalse(vm.state.value.isCloudBackupAvailable)
    }

    @Test
    fun `session emits Authenticated maps to SignedIn with email`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid1", email = "user@example.com")))
        advanceUntilIdle()

        val session: SessionUiState = vm.state.value.session
        assertIs<SessionUiState.SignedIn>(session)
        assertEquals("user@example.com", session.email)
    }

    @Test
    fun `session emits Authenticated with null email maps to SignedIn with null email`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid2", email = null)))
        advanceUntilIdle()

        val session: SessionUiState = vm.state.value.session
        assertIs<SessionUiState.SignedIn>(session)
        assertEquals(null, session.email)
    }

    @Test
    fun `session emits NotAuthenticated maps to SignedOut`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        sessionFlow.emit(SessionStatus.NotAuthenticated)
        advanceUntilIdle()

        assertEquals(SessionUiState.SignedOut, vm.state.value.session)
    }

    @Test
    fun `SignOut intent invokes SignOutUseCase and emits SessionClosed notify effect on Revoked`() =
        runTest(testDispatcher) {
            coEvery { signOut.invoke() } returns SignOutResult.Revoked

            val vm: ProfileViewModel = buildViewModel()
            val effects: MutableList<ProfileEffect> = mutableListOf()
            val job: Job = launch { vm.effect.collect { effects.add(it) } }

            vm.onIntent(ProfileIntent.SignOut)
            advanceUntilIdle()

            coVerify(exactly = 1) { signOut.invoke() }
            assertTrue(
                effects.any { it is ProfileEffect.Notify && it.message == ProfileMessage.SessionClosed },
                "Expected SessionClosed notify not found in $effects",
            )

            job.cancel()
        }

    @Test
    fun `SignOut intent emits SessionClosedLocallyOnly notify effect on LocalOnly, not SessionClosed`() =
        runTest(testDispatcher) {
            coEvery { signOut.invoke() } returns SignOutResult.LocalOnly

            val vm: ProfileViewModel = buildViewModel()
            val effects: MutableList<ProfileEffect> = mutableListOf()
            val job: Job = launch { vm.effect.collect { effects.add(it) } }

            vm.onIntent(ProfileIntent.SignOut)
            advanceUntilIdle()

            coVerify(exactly = 1) { signOut.invoke() }
            assertTrue(
                effects.any { it is ProfileEffect.Notify && it.message == ProfileMessage.SessionClosedLocallyOnly },
                "Expected SessionClosedLocallyOnly notify not found in $effects",
            )
            assertTrue(
                effects.none { it is ProfileEffect.Notify && it.message == ProfileMessage.SessionClosed },
                "LocalOnly must not produce the SessionClosed (clean-revoke) notify: $effects",
            )

            job.cancel()
        }

    @Test
    fun `SignOut failure emits ShowError effect`() = runTest(testDispatcher) {
        coEvery { signOut.invoke() } throws DomainException.NetworkUnavailable(RuntimeException("no network"))

        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(ProfileIntent.SignOut)
        advanceUntilIdle()

        assertTrue(
            effects.any { it is ProfileEffect.ShowError && it.error is DomainException.NetworkUnavailable },
            "Expected ShowError(NetworkUnavailable) not found in $effects",
        )

        job.cancel()
    }

    @Test
    fun `ExportRequested happy path emits ExportReady with the generated json`() = runTest(testDispatcher) {
        val expectedJson: String = """{"version":"1.0","data":[]}"""
        coEvery { backupRepository.exportToJson(any(), any()) } returns expectedJson

        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()

        val exportReady: ProfileEffect.ExportReady? =
            effects.filterIsInstance<ProfileEffect.ExportReady>().firstOrNull()
        assertEquals(expectedJson, exportReady?.json, "Expected ExportReady($expectedJson) not found in $effects")
        assertEquals(ProfileOp.None, vm.state.value.op)

        job.cancel()
    }

    @Test
    fun `the backup export is named after the injected today`() = runTest(testDispatcher) {
        coEvery { backupRepository.exportToJson(any(), any()) } returns "{}"
        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }
        advanceUntilIdle()
        today.value = LocalDate(2026, 9, 30)

        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()

        assertEquals(
            listOf("justchill-backup-2026-09-30.json"),
            effects.filterIsInstance<ProfileEffect.ExportReady>().map { it.fileName },
        )

        job.cancel()
    }

    @Test
    fun `a saved ExportFinished tells the user the export is done`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()

        val messages: List<ProfileMessage> = notifiedBy(vm, ProfileIntent.ExportFinished(saved = true))

        assertEquals(listOf(ProfileMessage.ExportDone), messages)
    }

    @Test
    fun `a failed ExportFinished tells the user the export failed`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()

        val messages: List<ProfileMessage> = notifiedBy(vm, ProfileIntent.ExportFinished(saved = false))

        assertEquals(listOf(ProfileMessage.ExportFailed), messages)
    }

    @Test
    fun `ExportRequested stamps the injected app version into the backup`() = runTest(testDispatcher) {
        coEvery { backupRepository.exportToJson(any(), any()) } returns "{}"

        val vm: ProfileViewModel = buildViewModel()

        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()

        coVerify(exactly = 1) { backupRepository.exportToJson(any(), "1.0.0") }
    }

    @Test
    fun `ExportRequested stamps exportedAt from the injected clock`() = runTest(testDispatcher) {
        val exportedAt: CapturingSlot<Long> = slot()
        coEvery { backupRepository.exportToJson(capture(exportedAt), any()) } returns "{}"

        val vm: ProfileViewModel = buildViewModel()

        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()

        assertEquals(fixedNow.toEpochMilliseconds(), exportedAt.captured)
    }

    @Test
    fun `ExportRequested on DatabaseError emits ShowError effect`() = runTest(testDispatcher) {
        val cause = RuntimeException("db failure")
        coEvery { backupRepository.exportToJson(any(), any()) } throws DomainException.DatabaseError(cause)

        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()

        assertTrue(
            effects.any { it is ProfileEffect.ShowError && it.error is DomainException.DatabaseError },
            "Expected ShowError(DatabaseError) not found in $effects",
        )
        assertEquals(ProfileOp.None, vm.state.value.op)

        job.cancel()
    }

    @Test
    fun `ExportRequested on Unknown error emits ShowError effect`() = runTest(testDispatcher) {
        coEvery { backupRepository.exportToJson(any(), any()) } throws
            DomainException.Unknown(RuntimeException("serialize error"))

        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()

        assertTrue(
            effects.any { it is ProfileEffect.ShowError && it.error is DomainException.Unknown },
            "Expected ShowError(Unknown) not found in $effects",
        )
        assertEquals(ProfileOp.None, vm.state.value.op)

        job.cancel()
    }

    @Test
    fun `ExportRequested while import in flight is a no-op that reports OperationInProgress`() =
        runTest(testDispatcher) {
            val gate: CompletableDeferred<Unit> = CompletableDeferred()
            coEvery { importData(any()) } coAnswers {
                gate.await()
                error("unreachable")
            }

            val vm: ProfileViewModel = buildViewModel()

            vm.onIntent(ProfileIntent.ImportJson("{}"))
            advanceUntilIdle()

            assertEquals(ProfileOp.Importing, vm.state.value.op)

            val effects: MutableList<ProfileEffect> = mutableListOf()
            val job: Job = launch { vm.effect.collect { effects.add(it) } }

            vm.onIntent(ProfileIntent.ExportRequested)
            advanceUntilIdle()

            assertTrue(
                effects.singleOrNull() == ProfileEffect.Notify(ProfileMessage.OperationInProgress),
                "Expected exactly one OperationInProgress notify, got: $effects",
            )

            gate.cancel()
            job.cancel()
        }

    @Test
    fun `ExportRequested re-fire while in flight emits OperationInProgress and does not re-invoke`() =
        runTest(testDispatcher) {
            val gate: CompletableDeferred<Unit> = CompletableDeferred()
            coEvery { backupRepository.exportToJson(any(), any()) } coAnswers {
                gate.await()
                ""
            }

            val vm: ProfileViewModel = buildViewModel()
            val effects: MutableList<ProfileEffect> = mutableListOf()
            val job: Job = launch { vm.effect.collect { effects.add(it) } }

            vm.onIntent(ProfileIntent.ExportRequested)
            advanceUntilIdle()

            assertEquals(ProfileOp.Exporting, vm.state.value.op)

            vm.onIntent(ProfileIntent.ExportRequested)
            advanceUntilIdle()

            coVerify(exactly = 1) { backupRepository.exportToJson(any(), any()) }
            assertTrue(
                effects.any { it is ProfileEffect.Notify && it.message == ProfileMessage.OperationInProgress },
                "Expected OperationInProgress notify not found in $effects",
            )

            gate.cancel()
            job.cancel()
        }

    @Test
    fun `DeleteAccount success emits AccountDeleted notify`() = runTest(testDispatcher) {
        coEvery { deleteUserAccount.invoke() } returns Unit

        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(ProfileIntent.DeleteAccountConfirmed)
        advanceUntilIdle()

        coVerify(exactly = 1) { deleteUserAccount.invoke() }
        assertTrue(
            effects.any { it is ProfileEffect.Notify && it.message == ProfileMessage.AccountDeleted },
            "Expected AccountDeleted notify not found in $effects",
        )

        job.cancel()
    }

    @Test
    fun `DeleteAccount failure emits ShowError and resets op`() = runTest(testDispatcher) {
        coEvery { deleteUserAccount.invoke() } throws DomainException.NetworkUnavailable(RuntimeException("no network"))

        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(ProfileIntent.DeleteAccountConfirmed)
        advanceUntilIdle()

        assertTrue(
            effects.any { it is ProfileEffect.ShowError && it.error is DomainException.NetworkUnavailable },
            "Expected ShowError(NetworkUnavailable) not found in $effects",
        )
        assertEquals(ProfileOp.None, vm.state.value.op, "op must reset after a failed deletion")

        job.cancel()
    }

    @Test
    fun `DeleteAccount re-fire while in flight emits OperationInProgress, ignores the re-fire, and resets op`() =
        runTest(testDispatcher) {
            val gate: CompletableDeferred<Unit> = CompletableDeferred()
            coEvery { deleteUserAccount.invoke() } coAnswers { gate.await() }

            val vm: ProfileViewModel = buildViewModel()
            val effects: MutableList<ProfileEffect> = mutableListOf()
            val job: Job = launch { vm.effect.collect { effects.add(it) } }

            vm.onIntent(ProfileIntent.DeleteAccountConfirmed)
            advanceUntilIdle()
            assertEquals(ProfileOp.DeletingAccount, vm.state.value.op, "op must be DeletingAccount while in flight")

            vm.onIntent(ProfileIntent.DeleteAccountConfirmed)
            advanceUntilIdle()

            coVerify(exactly = 1) { deleteUserAccount.invoke() }
            assertTrue(
                effects.any { it is ProfileEffect.Notify && it.message == ProfileMessage.OperationInProgress },
                "Expected OperationInProgress notify not found in $effects",
            )

            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(ProfileOp.None, vm.state.value.op, "op must reset after the delete completes")

            job.cancel()
        }

    private suspend fun signIn() {
        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "uid-backup", email = "a@b.com")))
    }

    @Test
    fun `BackUpNow asks the orchestrator for a MANUAL cycle`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        signIn()
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.BackUpNow)
        advanceUntilIdle()

        verify(exactly = 1) { backupController.requestBackup(manual = true) }
    }

    @Test
    fun `BackUpNow while another op is in flight reports OperationInProgress and asks for nothing`() =
        runTest(testDispatcher) {
            val gate: CompletableDeferred<Unit> = CompletableDeferred()
            coEvery { backupRepository.exportToJson(any(), any()) } coAnswers {
                gate.await()
                ""
            }

            val vm: ProfileViewModel = buildViewModel()
            signIn()
            advanceUntilIdle()

            val effects: MutableList<ProfileEffect> = mutableListOf()
            val job: Job = launch { vm.effect.collect { effects.add(it) } }

            vm.onIntent(ProfileIntent.ExportRequested)
            advanceUntilIdle()
            assertEquals(ProfileOp.Exporting, vm.state.value.op)

            vm.onIntent(ProfileIntent.BackUpNow)
            advanceUntilIdle()

            verify(exactly = 0) { backupController.requestBackup(any()) }
            assertTrue(
                effects.any { it is ProfileEffect.Notify && it.message == ProfileMessage.OperationInProgress },
                "Expected OperationInProgress notify not found in $effects",
            )

            gate.cancel()
            job.cancel()
        }

    @Test
    fun `BackUpNow while signed out is refused at the button and asks for nothing`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        sessionFlow.emit(SessionStatus.NotAuthenticated)
        advanceUntilIdle()

        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(ProfileIntent.BackUpNow)
        advanceUntilIdle()

        verify(exactly = 0) { backupController.requestBackup(any()) }
        assertTrue(
            effects.any { it is ProfileEffect.Notify && it.message == ProfileMessage.BackupNeedsAccount },
            "Expected BackupNeedsAccount notify not found in $effects",
        )

        job.cancel()
    }

    @Test
    fun `isBackingUp drives the op into BackingUp and back out`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        assertEquals(ProfileOp.None, vm.state.value.op)

        backingUpFlow.value = true
        advanceUntilIdle()
        assertEquals(ProfileOp.BackingUp, vm.state.value.op)

        backingUpFlow.value = false
        advanceUntilIdle()
        assertEquals(ProfileOp.None, vm.state.value.op, "The op must clear when the cycle ends")
    }

    @Test
    fun `an automatic backup starting mid-export does not steal the op slot`() = runTest(testDispatcher) {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        coEvery { backupRepository.exportToJson(any(), any()) } coAnswers {
            gate.await()
            ""
        }

        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()
        assertEquals(ProfileOp.Exporting, vm.state.value.op)

        backingUpFlow.value = true
        advanceUntilIdle()
        assertEquals(ProfileOp.Exporting, vm.state.value.op, "A backup must not claim a slot it did not take")

        backingUpFlow.value = false
        advanceUntilIdle()
        assertEquals(ProfileOp.Exporting, vm.state.value.op, "A backup must not release an op it never held")

        gate.cancel()
    }

    @Test
    fun `a successful backup cycle notifies BackupDone`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }
        advanceUntilIdle()

        backupEvents.emit(BackupEvent.Succeeded)
        advanceUntilIdle()

        assertTrue(
            effects.any { it is ProfileEffect.Notify && it.message == ProfileMessage.BackupDone },
            "Expected BackupDone notify not found in $effects",
        )

        job.cancel()
    }

    @Test
    fun `a failed backup notifies BackupFailed and never signs out or raises a session error`() =
        runTest(testDispatcher) {
            val vm: ProfileViewModel = buildViewModel()
            val effects: MutableList<ProfileEffect> = mutableListOf()
            val job: Job = launch { vm.effect.collect { effects.add(it) } }
            advanceUntilIdle()

            backupEvents.emit(BackupEvent.Failed(DomainException.Unauthorized("the signed-in account changed")))
            advanceUntilIdle()

            assertTrue(
                effects.any { it is ProfileEffect.Notify && it.message is ProfileMessage.BackupFailed },
                "Expected BackupFailed notify not found in $effects",
            )
            assertTrue(
                effects.none { it is ProfileEffect.ShowError },
                "A backup failure must never become a ShowError — that is the effect toUserMessage() reads: $effects",
            )
            coVerify(exactly = 0) { signOut.invoke() }

            job.cancel()
        }

    @Test
    fun `an Unauthorized backup failure is not rendered as the expired-credentials message`() =
        runTest(testDispatcher) {
            val vm: ProfileViewModel = buildViewModel()
            val effects: MutableList<ProfileEffect> = mutableListOf()
            val job: Job = launch { vm.effect.collect { effects.add(it) } }
            advanceUntilIdle()

            backupEvents.emit(BackupEvent.Failed(DomainException.Unauthorized("the signed-in account changed")))
            advanceUntilIdle()

            val shown: String? = effects.filterIsInstance<ProfileEffect.Notify>().firstOrNull()?.message?.toText()
            assertEquals(
                "Tu sesión ya no vale para respaldar — vuelve a iniciar sesión.",
                shown,
                "A backup failure must read as a backup failure",
            )

            job.cancel()
        }

    @Test
    fun `a backup that failed while the screen was hidden is not read after a later one succeeded`() =
        runTest(testDispatcher) {
            val vm: ProfileViewModel = buildViewModel()
            val effects: MutableList<ProfileEffect> = mutableListOf()
            val job: Job = launch { vm.effect.collect { effects.add(it) } }
            advanceUntilIdle()
            vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false))

            backupEvents.emit(BackupEvent.Failed(DomainException.NetworkUnavailable(IllegalStateException("offline"))))
            advanceUntilIdle()
            disclosedHealthFlow.value = disclosedHealthFlow.value.copy(mark = BackupMark.uploadedAt(2_000L))
            vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))
            advanceUntilIdle()

            assertEquals(emptyList(), effects)

            job.cancel()
        }

    @Test
    fun `an unrestorable backup found while hidden is read on return`() = runTest(testDispatcher) {
        assertEquals(
            listOf<ProfileMessage>(ProfileMessage.BackupNotVerified(pairsInspected = 2)),
            readAfterAHiddenVerification(laterBackupAt = null),
        )
    }

    @Test
    fun `an unrestorable backup found while hidden is not read once a newer backup exists`() = runTest(testDispatcher) {
        assertEquals(emptyList(), readAfterAHiddenVerification(laterBackupAt = 2_000L))
    }

    private suspend fun TestScope.readAfterAHiddenVerification(laterBackupAt: Long?): List<ProfileMessage> {
        val verification: CompletableDeferred<BackupVerification> = CompletableDeferred()
        coEvery { backupVerifier.verifyLatest() } coAnswers { verification.await() }
        coEvery { getBackupStaleness(any()) } returns BackupStaleness(daysSinceLastBackup = 0, isStale = false)
        disclosedHealthFlow.value = disclosedHealthFlow.value.copy(mark = BackupMark.uploadedAt(1_000L))
        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "u1", email = "ana@example.com")))
        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }
        advanceUntilIdle()
        vm.onIntent(ProfileIntent.VerifyBackup)
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false))

        verification.complete(BackupVerification.NothingVerified(pairsInspected = 2))
        advanceUntilIdle()
        if (laterBackupAt != null) {
            disclosedHealthFlow.value = disclosedHealthFlow.value.copy(mark = BackupMark.uploadedAt(laterBackupAt))
        }
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))
        advanceUntilIdle()
        job.cancel()
        return effects.filterIsInstance<ProfileEffect.Notify>().map { it.message }
    }

    private fun TestScope.notifiedBy(vm: ProfileViewModel, intent: ProfileIntent): List<ProfileMessage> {
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }
        advanceUntilIdle()

        vm.onIntent(intent)
        advanceUntilIdle()

        job.cancel()
        return effects.filterIsInstance<ProfileEffect.Notify>().map { it.message }
    }

    @Test
    fun `VerifyBackup reports the snapshot that verified, naming the file and the counts it holds`() =
        runTest(testDispatcher) {
            coEvery { backupVerifier.verifyLatest() } returns VERIFIED_NEWEST
            val vm: ProfileViewModel = buildViewModel()
            signIn()

            val messages: List<ProfileMessage> = notifiedBy(vm, ProfileIntent.VerifyBackup)

            assertEquals(listOf(ProfileMessage.BackupVerified(VERIFIED_NEWEST)), messages)
            assertEquals(
                "Verificado: backup-v3-2026-08-16T14-22-08Z.json — 1 cuenta, 23 categorías, " +
                    "412 movimientos, 3 recurrentes, 1 préstamo, 2 abonos",
                messages.single().toText(),
            )
        }

    @Test
    fun `VerifyBackup that walked back to an older pair says so instead of reading as a plain success`() =
        runTest(testDispatcher) {
            coEvery { backupVerifier.verifyLatest() } returns VERIFIED_NEWEST.copy(isNewestPair = false)
            val vm: ProfileViewModel = buildViewModel()
            signIn()

            val shown: String = notifiedBy(vm, ProfileIntent.VerifyBackup).single().toText()

            assertTrue(shown.startsWith("Verificado un respaldo más antiguo:"), shown)
        }

    @Test
    fun `VerifyBackup that found nothing to verify is not reported as pairs that failed`() = runTest(testDispatcher) {
        coEvery { backupVerifier.verifyLatest() } returns BackupVerification.NoSnapshots
        val vm: ProfileViewModel = buildViewModel()
        signIn()

        val messages: List<ProfileMessage> = notifiedBy(vm, ProfileIntent.VerifyBackup)

        assertEquals(listOf(ProfileMessage.BackupNotVerified(pairsInspected = 0)), messages)
    }

    @Test
    fun `VerifyBackup where no pair verified reports how many were inspected`() = runTest(testDispatcher) {
        coEvery { backupVerifier.verifyLatest() } returns BackupVerification.NothingVerified(pairsInspected = 5)
        val vm: ProfileViewModel = buildViewModel()
        signIn()

        val messages: List<ProfileMessage> = notifiedBy(vm, ProfileIntent.VerifyBackup)

        assertEquals(listOf(ProfileMessage.BackupNotVerified(pairsInspected = 5)), messages)
    }

    @Test
    fun `VerifyBackup while signed out asks for an account instead of inviting a retry`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        sessionFlow.emit(SessionStatus.NotAuthenticated)

        val messages: List<ProfileMessage> = notifiedBy(vm, ProfileIntent.VerifyBackup)

        coVerify(exactly = 0) { backupVerifier.verifyLatest() }
        assertEquals(listOf(ProfileMessage.BackupNeedsAccount), messages)
        assertEquals(ProfileOp.None, vm.state.value.op, "a refusal never takes the op slot")
    }

    @Test
    fun `a failed verification notifies and never signs out or raises a session error`() = runTest(testDispatcher) {
        coEvery {
            backupVerifier.verifyLatest()
        } throws DomainException.NetworkUnavailable(IllegalStateException("the socket died mid-download"))

        val vm: ProfileViewModel = buildViewModel()
        signIn()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.VerifyBackup)
        advanceUntilIdle()

        assertEquals(
            listOf<ProfileEffect>(ProfileEffect.Notify(ProfileMessage.BackupVerifyFailed)),
            effects.toList(),
            "A verification failure is a Notify — a ShowError would read as expired credentials",
        )
        coVerify(exactly = 0) { signOut.invoke() }
        assertEquals(ProfileOp.None, vm.state.value.op, "the op must clear after a failed verification")

        job.cancel()
    }

    @Test
    fun `VerifyBackup holds the op slot while it runs, and refuses a second tap`() = runTest(testDispatcher) {
        val gate: CompletableDeferred<BackupVerification> = CompletableDeferred()
        coEvery { backupVerifier.verifyLatest() } coAnswers { gate.await() }

        val vm: ProfileViewModel = buildViewModel()
        signIn()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.VerifyBackup)
        advanceUntilIdle()
        assertEquals(ProfileOp.VerifyingBackup, vm.state.value.op)

        vm.onIntent(ProfileIntent.VerifyBackup)
        advanceUntilIdle()

        coVerify(exactly = 1) { backupVerifier.verifyLatest() }
        assertTrue(
            effects.any { it is ProfileEffect.Notify && it.message == ProfileMessage.OperationInProgress },
            "Expected OperationInProgress notify not found in $effects",
        )

        gate.complete(BackupVerification.NoSnapshots)
        advanceUntilIdle()
        assertEquals(ProfileOp.None, vm.state.value.op)

        job.cancel()
    }

    @Test
    fun `VerifyBackup while a backup cycle is running asks the verifier for nothing`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        signIn()
        backingUpFlow.value = true
        advanceUntilIdle()

        val messages: List<ProfileMessage> = notifiedBy(vm, ProfileIntent.VerifyBackup)

        coVerify(exactly = 0) { backupVerifier.verifyLatest() }
        assertEquals(listOf(ProfileMessage.OperationInProgress), messages)
    }

    @Test
    fun `the delete account dialog opens and closes through intents`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.DeleteAccountClicked)
        advanceUntilIdle()
        assertEquals(ProfileDialog.DeleteAccount, vm.state.value.dialog)

        vm.onIntent(ProfileIntent.DialogDismissed)
        advanceUntilIdle()
        assertEquals(ProfileDialog.None, vm.state.value.dialog)
    }

    @Test
    fun `the import dialog opens and closes through intents`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.ImportClicked)
        advanceUntilIdle()
        assertEquals(ProfileDialog.Import, vm.state.value.dialog)

        vm.onIntent(ProfileIntent.DialogDismissed)
        advanceUntilIdle()
        assertEquals(ProfileDialog.None, vm.state.value.dialog)
    }

    @Test
    fun `confirming the account deletion closes its dialog`() = runTest(testDispatcher) {
        coEvery { deleteUserAccount.invoke() } returns Unit
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.DeleteAccountClicked)
        vm.onIntent(ProfileIntent.DeleteAccountConfirmed)
        advanceUntilIdle()

        assertEquals(ProfileDialog.None, vm.state.value.dialog)
    }

    @Test
    fun `an operation asked from a sheet closes it, so its message is not behind it`() = runTest(testDispatcher) {
        val operations: List<ProfileIntent> = listOf(
            ProfileIntent.BackUpNow,
            ProfileIntent.VerifyBackup,
            ProfileIntent.AcknowledgeBackupDestination,
            ProfileIntent.SignOut,
        )

        for (operation: ProfileIntent in operations) {
            val vm: ProfileViewModel = buildViewModel()
            vm.onIntent(ProfileIntent.BackupClicked)
            assertEquals(ProfileDialog.Backup, vm.state.value.dialog)

            vm.onIntent(operation)

            assertEquals(ProfileDialog.None, vm.state.value.dialog, "$operation")
        }
    }

    @Test
    fun `nothing opens over a running operation`() = runTest(testDispatcher) {
        val openings: List<ProfileIntent> = listOf(
            ProfileIntent.ExportClicked,
            ProfileIntent.ImportClicked,
            ProfileIntent.BackupClicked,
            ProfileIntent.IdentityClicked,
            ProfileIntent.DeleteAccountClicked,
            ProfileIntent.ThemeClicked,
        )
        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val recording: Job = launch { vm.effect.collect { effect -> effects += effect } }
        backingUpFlow.value = true
        advanceUntilIdle()

        for (opening: ProfileIntent in openings) {
            vm.onIntent(opening)

            assertEquals(ProfileDialog.None, vm.state.value.dialog, "$opening")
        }

        advanceUntilIdle()
        val refusals: List<ProfileEffect> =
            openings.map { ProfileEffect.Notify(ProfileMessage.OperationInProgress) }
        assertEquals(refusals, effects)
        recording.cancel()
    }

    @Test
    fun `a refusal closes the sheet it was asked from, so its message is not behind it`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val recording: Job = launch { vm.effect.collect { effect -> effects += effect } }
        advanceUntilIdle()
        vm.onIntent(ProfileIntent.IdentityClicked)
        assertEquals(ProfileDialog.Identity, vm.state.value.dialog)
        backingUpFlow.value = true
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.DeleteAccountClicked)
        advanceUntilIdle()

        assertEquals(ProfileDialog.None, vm.state.value.dialog)
        assertEquals(listOf<ProfileEffect>(ProfileEffect.Notify(ProfileMessage.OperationInProgress)), effects)
        recording.cancel()
    }

    @Test
    fun `a session that ends closes what only a session can open`() = runTest(testDispatcher) {
        val openings: List<ProfileIntent> =
            listOf(ProfileIntent.BackupClicked, ProfileIntent.IdentityClicked, ProfileIntent.DeleteAccountClicked)

        for (opening: ProfileIntent in openings) {
            val vm: ProfileViewModel = buildViewModel()
            sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "ana", email = "ana@example.com")))
            advanceUntilIdle()
            vm.onIntent(opening)

            sessionFlow.emit(SessionStatus.NotAuthenticated)
            advanceUntilIdle()

            assertEquals(ProfileDialog.None, vm.state.value.dialog, "$opening")
        }
    }

    @Test
    fun `the page opens knowing the theme chosen`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel(themeSetting = HeldTheme(ThemeChoice.Phone))

        assertEquals(ThemeChoice.Phone, vm.state.value.theme)
    }

    @Test
    fun `choosing a theme keeps it and closes its sheet`() = runTest(testDispatcher) {
        val themeSetting = HeldTheme()
        val vm: ProfileViewModel = buildViewModel(themeSetting = themeSetting)
        vm.onIntent(ProfileIntent.ThemeClicked)
        assertEquals(ProfileDialog.Theme, vm.state.value.dialog)

        vm.onIntent(ProfileIntent.ThemeChosen(ThemeChoice.Light))
        advanceUntilIdle()

        assertEquals(ThemeChoice.Light, themeSetting.choice.value)
        assertEquals(ThemeChoice.Light, vm.state.value.theme)
        assertEquals(ProfileDialog.None, vm.state.value.dialog)
    }

    @Test
    fun `a session that ends leaves the theme sheet open`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        vm.onIntent(ProfileIntent.ThemeClicked)

        sessionFlow.emit(SessionStatus.NotAuthenticated)
        advanceUntilIdle()

        assertEquals(ProfileDialog.Theme, vm.state.value.dialog)
    }

    @Test
    fun `a session that ends leaves the export sheet open`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        vm.onIntent(ProfileIntent.ExportClicked)

        sessionFlow.emit(SessionStatus.NotAuthenticated)
        advanceUntilIdle()

        assertEquals(ProfileDialog.Export, vm.state.value.dialog)
    }
}

private val VERIFIED_NEWEST: BackupVerification.Verified = BackupVerification.Verified(
    fileName = "backup-v3-2026-08-16T14-22-08Z.json",
    rowCounts = BackupRowCounts(
        accounts = 1,
        categories = 23,
        transactions = 412,
        recurringMovements = 3,
        loans = 1,
        loanPayments = 2,
    ),
    isNewestPair = true,
)

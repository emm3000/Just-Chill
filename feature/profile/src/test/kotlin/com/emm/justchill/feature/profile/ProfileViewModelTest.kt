package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import com.emm.justchill.core.domain.shared.backup.SnapshotFileReader
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.profile.cloud.cloudCopyReaderOver
import com.emm.justchill.feature.profile.cloud.copiesFromElsewhereOver
import com.emm.justchill.feature.profile.identity.SessionUiState
import com.emm.justchill.feature.profile.replace.PhoneFileWriter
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
        fileReader: SnapshotFileReader = SnapshotFileReader { SnapshotFile.NotACopy },
    ): ProfileViewModel {
        every { getSessionStatus.invoke() } returns sessionFlow
        return ProfileViewModel(
            fileReader = fileReader,
            previewRestore = mockk(),
            restoreSnapshot = mockk(),
            backupController = backupController,
            cloudCopyReader = cloudCopyReaderOver(controller = backupController),
            hasCopiesFromElsewhere = copiesFromElsewhereOver(controller = backupController),
            backupAvailability = backupAvailability,
            exportTransactionsCsv = mockk(),
            themeSetting = themeSetting,
            phoneFileExport = PhoneFileExport(
                phoneFileWriter = PhoneFileWriter(
                    backupRepository = backupRepository,
                    todayFlow = todayFlow,
                    clock = fixedClock,
                    appVersion = "1.0.0",
                ),
                exportHistory = localExportHistory,
                todayFlow = todayFlow,
            ),
            rows = ProfileRowsReader(
                todayFlow = todayFlow,
                monthlyLimitRepository = FakeMonthlyLimits(),
                categoryRepository = categoryRepository,
                accountRepository = ReadOnlyAccountRepository(),
                getSessionStatus = getSessionStatus,
            ),
            todayFlow = todayFlow,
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

        val messages: List<ProfileMessage> = notifiedBy(vm, ProfileIntent.ExportFinished(FileSaveResult.Saved))

        assertEquals(listOf(ProfileMessage.ExportDone), messages)
    }

    @Test
    fun `a failed ExportFinished tells the user the export failed`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()

        val messages: List<ProfileMessage> = notifiedBy(vm, ProfileIntent.ExportFinished(FileSaveResult.Failed))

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
        coEvery { backupRepository.exportToJson(any(), any()) } throws DomainException.DatabaseError(
            cause,
            isDefect = true,
        )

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
    fun `ExportRequested while a file is read is a no-op that reports OperationInProgress`() = runTest(testDispatcher) {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        val vm: ProfileViewModel = buildViewModel(
            fileReader = {
                gate.await()
                error("unreachable")
            },
        )

        vm.onIntent(ProfileIntent.CopyPicked("{}"))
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
    fun `a failed backup notifies BackupFailed and never raises a session error`() = runTest(testDispatcher) {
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
                "Tu sesión venció. Cierra sesión y vuelve a entrar para hacer la copia.",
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
    fun `nothing opens over a running operation`() = runTest(testDispatcher) {
        val openings: List<ProfileIntent> = listOf(
            ProfileIntent.ExportClicked,
            ProfileIntent.BringCopyClicked,
            ProfileIntent.ConsentReviewed,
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
        vm.onIntent(ProfileIntent.ExportClicked)
        assertEquals(ProfileDialog.Export, vm.state.value.dialog)
        backingUpFlow.value = true
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.ThemeClicked)
        advanceUntilIdle()

        assertEquals(ProfileDialog.None, vm.state.value.dialog)
        assertEquals(listOf<ProfileEffect>(ProfileEffect.Notify(ProfileMessage.OperationInProgress)), effects)
        recording.cancel()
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
    fun `where the cloud copy is off the account leaves with the session`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel(backupAvailability = FakeBackupAvailability(isAvailable = false))
        advanceUntilIdle()
        sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = "ana", email = "ana@example.com")))
        advanceUntilIdle()
        assertTrue(vm.state.value.hasIdentitySection)

        sessionFlow.emit(SessionStatus.NotAuthenticated)
        advanceUntilIdle()

        assertFalse(vm.state.value.hasIdentitySection)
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

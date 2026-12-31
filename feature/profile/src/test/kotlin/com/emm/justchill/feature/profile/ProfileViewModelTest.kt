package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeDriveCopyMemory
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import io.mockk.CapturingSlot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class ProfileViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val backupRepository: BackupRepository = mockk()

    private val categoryRepository: CategoryRepository = mockk {
        every { all() } returns flowOf(emptyList())
    }
    private val localExportHistory: ExportHistory = mockk(relaxed = true) {
        every { daysSinceLastExport(any()) } returns null
    }

    private val today: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, 8, 28))
    private val todayFlow = FakeTodayFlow(today)

    private val fixedNow: Instant = Instant.parse("2026-08-11T15:04:05Z")
    private val fixedClock: Clock = object : Clock {
        override fun now(): Instant = fixedNow
    }

    private fun buildViewModel(themeSetting: ThemeSetting = HeldTheme()): ProfileViewModel = ProfileViewModel(
        exportTransactionsCsv = mockk(),
        themeSetting = themeSetting,
        phoneFileExport = PhoneFileExport(
            backupRepository = backupRepository,
            exportHistory = localExportHistory,
            todayFlow = todayFlow,
            clock = fixedClock,
            appVersion = "1.0.0",
        ),
        rows = ProfileRowsReader(
            todayFlow = todayFlow,
            monthlyLimitRepository = FakeMonthlyLimits(),
            categoryRepository = categoryRepository,
            accountRepository = ReadOnlyAccountRepository(),
            driveAvailability = FakeBackupAvailability(isAvailable = false),
            driveCopyMemory = FakeDriveCopyMemory(),
            zone = TimeZone.UTC,
        ),
    )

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
        assertFalse(vm.state.value.isExporting)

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
        assertFalse(vm.state.value.isExporting)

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
        assertFalse(vm.state.value.isExporting)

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

            assertTrue(vm.state.value.isExporting)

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
    fun `a file saved from another page is counted on the way back`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false))
        every { localExportHistory.daysSinceLastExport(any()) } returns 0

        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))

        assertEquals(LastExportUi.DaysAgo(0), vm.state.value.lastExport)
    }

    @Test
    fun `two taps on save a copy open one picker`() = runTest(testDispatcher) {
        coEvery { backupRepository.exportToJson(any(), any()) } returns "{}"
        val vm: ProfileViewModel = buildViewModel()
        val effects: List<ProfileEffect> = effectsOf(vm)

        repeat(2) {
            vm.onIntent(ProfileIntent.ExportRequested)
            advanceUntilIdle()
        }

        assertEquals(listOf<ProfileEffect>(phoneFile), effects)
    }

    @Test
    fun `any end of a save lets another one start`() = runTest(testDispatcher) {
        coEvery { backupRepository.exportToJson(any(), any()) } returns "{}"
        for (result: FileSaveResult in FileSaveResult.entries) {
            val vm: ProfileViewModel = buildViewModel()
            val effects: List<ProfileEffect> = effectsOf(vm)
            vm.onIntent(ProfileIntent.ExportRequested)
            advanceUntilIdle()
            vm.onIntent(ProfileIntent.ExportFinished(result))

            vm.onIntent(ProfileIntent.ExportRequested)
            advanceUntilIdle()

            assertEquals(2, effects.count { effect -> effect == phoneFile }, "$result")
        }
    }

    @Test
    fun `a file ready with the page hidden does not hold the next save`() = runTest(testDispatcher) {
        coEvery { backupRepository.exportToJson(any(), any()) } returns "{}"
        val vm: ProfileViewModel = buildViewModel()
        val effects: List<ProfileEffect> = effectsOf(vm)
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false))
        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))

        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()

        assertEquals(phoneFile, effects.last())
    }

    private fun TestScope.effectsOf(vm: ProfileViewModel): List<ProfileEffect> {
        val effects: MutableList<ProfileEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect(effects::add) }
        return effects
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
            ProfileIntent.ThemeClicked,
        )
        val file: CompletableDeferred<String> = CompletableDeferred()
        coEvery { backupRepository.exportToJson(any(), any()) } coAnswers { file.await() }
        val vm: ProfileViewModel = buildViewModel()
        val effects: List<ProfileEffect> = effectsOf(vm)
        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()

        for (opening: ProfileIntent in openings) {
            vm.onIntent(opening)

            assertEquals(ProfileDialog.None, vm.state.value.dialog, "$opening")
        }

        advanceUntilIdle()
        val refusals: List<ProfileEffect> =
            openings.map { ProfileEffect.Notify(ProfileMessage.OperationInProgress) }
        assertEquals(refusals, effects)
        file.cancel()
    }

    @Test
    fun `a refusal closes the sheet it was asked from, so its message is not behind it`() = runTest(testDispatcher) {
        val file: CompletableDeferred<String> = CompletableDeferred()
        coEvery { backupRepository.exportToJson(any(), any()) } coAnswers { file.await() }
        val vm: ProfileViewModel = buildViewModel()
        val effects: List<ProfileEffect> = effectsOf(vm)
        vm.onIntent(ProfileIntent.ExportClicked)
        assertEquals(ProfileDialog.Export, vm.state.value.dialog)
        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.ThemeClicked)
        advanceUntilIdle()

        assertEquals(ProfileDialog.None, vm.state.value.dialog)
        assertEquals(listOf<ProfileEffect>(ProfileEffect.Notify(ProfileMessage.OperationInProgress)), effects)
        file.cancel()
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

    private companion object {
        val phoneFile: ProfileEffect = ProfileEffect.ExportReady("justchill-backup-2026-08-28.json", "{}")
    }
}

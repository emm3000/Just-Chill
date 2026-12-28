package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.auth.DeleteUserAccountUseCase
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SignOutUseCase
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupVerifier
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.GetBackupStalenessUseCase
import com.emm.justchill.core.domain.shared.backup.ImportDataUseCase
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class ProfileViewModelImportTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val backupRepository: BackupRepository = mockk(relaxed = true) {
        every { observeLatestLocalChangeAt() } returns flowOf(null)
    }
    private val importData: ImportDataUseCase = mockk()
    private val signOut: SignOutUseCase = mockk(relaxed = true)
    private val deleteUserAccount: DeleteUserAccountUseCase = mockk(relaxed = true)
    private val backupController: BackupController = mockk(relaxed = true) {
        every { isBackingUp } returns MutableStateFlow(false)
        every { events } returns emptyFlow()
        every { health } returns MutableStateFlow(BackupHealth.None)
    }
    private val backupVerifier: BackupVerifier = mockk()

    private val getBackupStaleness: GetBackupStalenessUseCase = mockk(relaxed = true)
    private val logger: DiagnosticsLogger = mockk(relaxed = true)
    private val getSessionStatus: GetSessionStatusUseCase = mockk(relaxed = true)
    private val categoryRepository: CategoryRepository = mockk {
        every { all() } returns flowOf(emptyList())
    }
    private val localExportHistory: ExportHistory = mockk(relaxed = true) {
        every { daysSinceLastExport(any()) } returns null
    }
    private val todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, 8, 28)))

    private val fixedClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-08-11T15:04:05Z")
    }

    private fun buildViewModel() = ProfileViewModel(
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
        backupAvailability = FakeBackupAvailability(isAvailable = false),
        exportTransactionsCsv = mockk(),
        themeSetting = HeldTheme(),
        appVersion = "1.0.0",
        clock = fixedClock,
    )

    @Test
    fun `ImportJson happy path emits ImportDone with all four counts`() = runTest(testDispatcher) {
        coEvery { importData(any()) } returns
            ImportStats(
                accounts = 2,
                categories = 5,
                transactions = 234,
                recurring = 6,
                loans = 14,
                loanPayments = 40,
                monthlyLimits = 0,
            )

        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(ProfileIntent.ImportJson("{}"))
        advanceUntilIdle()

        assertTrue(
            effects.any {
                it is ProfileEffect.Notify &&
                    it.message ==
                    ProfileMessage.ImportDone(transactions = 234, recurring = 6, loans = 14, loanPayments = 40)
            },
            "Expected ImportDone(234, 6, 14, 40) notify not found in $effects",
        )
        assertEquals(ProfileOp.None, vm.state.value.op)

        job.cancel()
    }

    @Test
    fun `ImportJson on ValidationError emits ShowError with the domain exception`() = runTest(testDispatcher) {
        coEvery { importData(any()) } throws DomainException.ValidationError("Archivo corrupto")

        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(ProfileIntent.ImportJson("{ bad }"))
        advanceUntilIdle()

        assertTrue(
            effects.any { it is ProfileEffect.ShowError && it.error is DomainException.ValidationError },
            "Expected ShowError(ValidationError) not found in $effects",
        )
        assertEquals(ProfileOp.None, vm.state.value.op)

        job.cancel()
    }

    @Test
    fun `ImportJson on non-ValidationError emits ImportFailed notify`() = runTest(testDispatcher) {
        coEvery { importData(any()) } throws DomainException.DatabaseError(RuntimeException("db"))

        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(ProfileIntent.ImportJson("{}"))
        advanceUntilIdle()

        assertTrue(
            effects.any { it is ProfileEffect.Notify && it.message == ProfileMessage.ImportFailed },
            "Expected ImportFailed notify not found in $effects",
        )
        assertEquals(ProfileOp.None, vm.state.value.op)

        job.cancel()
    }

    @Test
    fun `ImportJson resets op to None after completion`() = runTest(testDispatcher) {
        coEvery { importData(any()) } returns
            ImportStats(
                accounts = 1,
                categories = 1,
                transactions = 10,
                recurring = 0,
                loans = 0,
                loanPayments = 0,
                monthlyLimits = 0,
            )

        val vm: ProfileViewModel = buildViewModel()

        vm.onIntent(ProfileIntent.ImportJson("{}"))
        advanceUntilIdle()

        assertEquals(ProfileOp.None, vm.state.value.op)
    }

    @Test
    fun `ImportJson while export in flight is a no-op that reports OperationInProgress`() = runTest(testDispatcher) {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        coEvery { backupRepository.exportToJson(any(), any()) } coAnswers {
            gate.await()
            ""
        }

        val vm: ProfileViewModel = buildViewModel()

        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()

        assertEquals(ProfileOp.Exporting, vm.state.value.op)

        val effects: MutableList<ProfileEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(ProfileIntent.ImportJson("{}"))
        advanceUntilIdle()

        assertTrue(
            effects.singleOrNull() == ProfileEffect.Notify(ProfileMessage.OperationInProgress),
            "Expected exactly one OperationInProgress notify, got: $effects",
        )

        gate.cancel()
        job.cancel()
    }
}

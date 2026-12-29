package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.RecoveringRead
import com.emm.justchill.feature.profile.cloud.cloudCopyReaderOver
import com.emm.justchill.feature.profile.cloud.copiesFromElsewhereOver
import com.emm.justchill.feature.profile.replace.PhoneFileWriter
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.plus
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private const val ATTEMPTS_PER_READ: Int = 4

class ProfileViewModelRowDataTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val backupRepository: BackupRepository = mockk {
        every { observeLatestLocalChangeAt() } returns flowOf(null)
    }

    private val backupController: BackupController = mockk(relaxed = true) {
        every { isBackingUp } returns MutableStateFlow(false)
        every { events } returns MutableSharedFlow<BackupEvent>()
        every { health } returns MutableStateFlow(BackupHealth.None)
    }

    private val categoryRepository: CategoryRepository = mockk {
        every { all() } returns flowOf(emptyList())
    }
    private val limits: FakeMonthlyLimits = FakeMonthlyLimits()
    private var accounts: Flow<List<Account>> = flowOf(emptyList())
    private val localExportHistory: ExportHistory = mockk(relaxed = true) {
        every { daysSinceLastExport(any()) } returns null
    }

    private val july = YearMonth(2026, Month.JULY)
    private val august = YearMonth(2026, Month.AUGUST)
    private val today: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, 8, 28))

    private val getSessionStatus: GetSessionStatusUseCase = mockk(relaxed = true) {
        every { this@mockk.invoke() } returns MutableSharedFlow<SessionStatus>(replay = 1)
    }

    private fun category(id: String, type: CategoryType) = Category(
        categoryId = CategoryId(id),
        name = id,
        icon = "star",
        color = "green",
        categoryType = type,
    )

    private val todayFlow = FakeTodayFlow(today)

    private fun buildViewModel() = ProfileViewModel(
        fileReader = mockk(),
        previewRestore = mockk(),
        restoreSnapshot = mockk(),
        backupController = backupController,
        cloudCopyReader = cloudCopyReaderOver(),
        hasCopiesFromElsewhere = copiesFromElsewhereOver(),
        backupAvailability = FakeBackupAvailability(isAvailable = false),
        exportTransactionsCsv = mockk(),
        themeSetting = HeldTheme(),
        phoneFileExport = PhoneFileExport(
            phoneFileWriter = PhoneFileWriter(
                backupRepository = backupRepository,
                todayFlow = todayFlow,
                clock = object : Clock {
                    override fun now(): Instant = Instant.parse("2026-08-28T15:04:05Z")
                },
                appVersion = "1.0.0",
            ),
            exportHistory = localExportHistory,
            todayFlow = todayFlow,
        ),
        rows = ProfileRowsReader(
            todayFlow = todayFlow,
            monthlyLimitRepository = limits,
            categoryRepository = categoryRepository,
            accountRepository = ReadOnlyAccountRepository(accounts),
            getSessionStatus = getSessionStatus,
        ),
        todayFlow = todayFlow,
    )

    @Test
    fun `the categories row counts the ledger's own categories, whatever their type`() = runTest(testDispatcher) {
        val categories: List<Category> = listOf(
            category("c1", CategoryType.Income),
            category("c2", CategoryType.Spend),
            category("c3", CategoryType.Spend),
        )
        every { categoryRepository.all() } returns flowOf(categories)

        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals(3, vm.state.value.categoryCount)
    }

    @Test
    fun `returning after a failed read of the categories counts them`() = runTest(testDispatcher) {
        val categories: RecoveringRead<List<Category>> = unreadableCategories()
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        assertTrue(vm.state.value.hasCategoryReadFailed)
        assertNull(vm.state.value.categoryCount)

        categories.isReadable = true
        leaveAndReturn(vm)

        assertEquals(1, vm.state.value.categoryCount)
        assertFalse(vm.state.value.hasCategoryReadFailed)
    }

    @Test
    fun `leaving the tab does not read the categories again`() = runTest(testDispatcher) {
        val categories: RecoveringRead<List<Category>> = unreadableCategories()
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false))
        advanceUntilIdle()

        assertEquals(ATTEMPTS_PER_READ, categories.attempts)
    }

    @Test
    fun `returning after the categories were read reads nothing`() = runTest(testDispatcher) {
        val categories: RecoveringRead<List<Category>> = unreadableCategories()
        categories.isReadable = true
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        leaveAndReturn(vm)

        assertEquals(1, vm.state.value.categoryCount)
        assertEquals(1, categories.attempts)
    }

    @Test
    fun `returning twice while the categories are being retried starts no second read`() = runTest(testDispatcher) {
        val categories: RecoveringRead<List<Category>> = unreadableCategories()
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        repeat(2) {
            vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false))
            vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))
            runCurrent()
        }
        advanceUntilIdle()

        assertEquals(2 * ATTEMPTS_PER_READ, categories.attempts)
    }

    @Test
    fun `a failed read of the categories is announced once`() = runTest(testDispatcher) {
        unreadableCategories()
        val vm: ProfileViewModel = buildViewModel()
        val effects: List<ProfileEffect> = recordEffects(vm)

        advanceUntilIdle()

        val readError: ProfileEffect = effects.single()
        assertIs<ProfileEffect.ShowReadError>(readError)
        assertIs<DomainException.DatabaseReadError>(readError.error)
    }

    @Test
    fun `a read of the categories that fails while hidden leaves no message for the return`() =
        runTest(testDispatcher) {
            val categories: RecoveringRead<List<Category>> = unreadableCategories()
            val vm: ProfileViewModel = buildViewModel()
            val effects: List<ProfileEffect> = recordEffects(vm)
            vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false))
            advanceUntilIdle()
            assertTrue(vm.state.value.hasCategoryReadFailed)

            categories.isReadable = true
            vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))
            advanceUntilIdle()

            assertEquals(emptyList(), effects)
        }

    @Test
    fun `the row of what you pay with names the accounts of the ledger`() = runTest(testDispatcher) {
        accounts = flowOf(listOf(account("Yape"), account("Efectivo")))

        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals(listOf("Yape", "Efectivo"), vm.state.value.accountNames)
    }

    @Test
    fun `accounts that could not be read are not an empty list`() = runTest(testDispatcher) {
        accounts = RecoveringRead(listOf(account("Yape"))).read()

        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        assertTrue(vm.state.value.hasAccountReadFailed)
        assertNull(vm.state.value.accountNames)
    }

    @Test
    fun `returning after a failed read of the accounts names them`() = runTest(testDispatcher) {
        val read: RecoveringRead<List<Account>> = RecoveringRead(listOf(account("Yape")))
        accounts = read.read()
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        read.isReadable = true
        leaveAndReturn(vm)

        assertEquals(listOf("Yape"), vm.state.value.accountNames)
        assertFalse(vm.state.value.hasAccountReadFailed)
    }

    @Test
    fun `the row of the limit has the one of this month`() = runTest(testDispatcher) {
        limits.changes = listOf(MonthlyLimit(july, Money(90_000L)), MonthlyLimit(august, Money(180_000L)))

        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals(MonthlyLimitUi.Answered(Money(180_000L)), vm.state.value.monthlyLimit)
    }

    @Test
    fun `a limit removed is no limit in its row`() = runTest(testDispatcher) {
        limits.changes = listOf(MonthlyLimit(july, Money(180_000L)))
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        assertEquals(MonthlyLimitUi.Answered(Money(180_000L)), vm.state.value.monthlyLimit)

        limits.replaceFromMonthOn(MonthlyLimit(august, amount = null))
        advanceUntilIdle()

        assertEquals(MonthlyLimitUi.Answered(amount = null), vm.state.value.monthlyLimit)
    }

    @Test
    fun `the row of the limit moves to the new month at midnight`() = runTest(testDispatcher) {
        today.value = LocalDate(2026, Month.JULY, 31)
        limits.changes = listOf(MonthlyLimit(july, Money(90_000L)), MonthlyLimit(august, Money(180_000L)))
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        assertEquals(MonthlyLimitUi.Answered(Money(90_000L)), vm.state.value.monthlyLimit)

        today.value = LocalDate(2026, Month.AUGUST, 1)
        advanceUntilIdle()

        assertEquals(MonthlyLimitUi.Answered(Money(180_000L)), vm.state.value.monthlyLimit)
    }

    @Test
    fun `a new day of the same month goes on with the limit it was reading`() = runTest(testDispatcher) {
        limits.changes = listOf(MonthlyLimit(august, Money(180_000L)))
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        limits.isReadable = false
        today.value = LocalDate(2026, Month.AUGUST, 29)
        advanceUntilIdle()
        limits.changes = listOf(MonthlyLimit(august, Money(200_000L)))
        advanceUntilIdle()

        assertEquals(MonthlyLimitUi.Answered(Money(200_000L)), vm.state.value.monthlyLimit)
    }

    @Test
    fun `a limit that could not be read is not called none`() = runTest(testDispatcher) {
        limits.isReadable = false

        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals(MonthlyLimitUi.Unreadable, vm.state.value.monthlyLimit)
    }

    @Test
    fun `returning after a failed read of the limit reads it`() = runTest(testDispatcher) {
        limits.changes = listOf(MonthlyLimit(august, Money(180_000L)))
        limits.isReadable = false
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        limits.isReadable = true
        leaveAndReturn(vm)

        assertEquals(MonthlyLimitUi.Answered(Money(180_000L)), vm.state.value.monthlyLimit)
    }

    @Test
    fun `a limit read once stays when a later read fails`() = runTest(testDispatcher) {
        limits.changes = listOf(MonthlyLimit(july, Money(180_000L)))
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        limits.isReadable = false
        today.value = LocalDate(2026, Month.SEPTEMBER, 1)
        advanceUntilIdle()

        assertEquals(MonthlyLimitUi.Answered(Money(180_000L)), vm.state.value.monthlyLimit)
    }

    private fun account(name: String): Account = Account(accountId = AccountId(name), name = name)

    private fun unreadableCategories(): RecoveringRead<List<Category>> {
        val categories: RecoveringRead<List<Category>> = RecoveringRead(listOf(category("c1", CategoryType.Income)))
        every { categoryRepository.all() } returns categories.read()
        return categories
    }

    private fun TestScope.leaveAndReturn(vm: ProfileViewModel) {
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false))
        advanceUntilIdle()
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))
        advanceUntilIdle()
    }

    private fun TestScope.recordEffects(vm: ProfileViewModel): List<ProfileEffect> {
        val effects: MutableList<ProfileEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect { effects += it } }
        return effects
    }

    @Test
    fun `a saved ExportFinished records the export, so the row stops saying Nunca`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        assertEquals(LastExportUi.Never, vm.state.value.lastExport)

        every { localExportHistory.daysSinceLastExport(any()) } returns 0
        vm.onIntent(ProfileIntent.ExportFinished(FileSaveResult.Saved))
        advanceUntilIdle()

        verify { localExportHistory.recordExport() }
        assertEquals(LastExportUi.DaysAgo(0), vm.state.value.lastExport)
    }

    @Test
    fun `a failed ExportFinished records nothing, so the row keeps saying Nunca`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.ExportFinished(FileSaveResult.Failed))
        advanceUntilIdle()

        verify(exactly = 0) { localExportHistory.recordExport() }
        assertEquals(LastExportUi.Never, vm.state.value.lastExport)
    }

    @Test
    fun `requesting an export does not record one`() = runTest(testDispatcher) {
        coEvery { backupRepository.exportToJson(any(), any()) } returns "{}"

        val vm: ProfileViewModel = buildViewModel()
        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()

        verify(exactly = 0) { localExportHistory.recordExport() }
        assertEquals(LastExportUi.Never, vm.state.value.lastExport)
    }

    @Test
    fun `the export label ages across midnight with no intent in between`() = runTest(testDispatcher) {
        val exportDay: LocalDate = today.value
        val nextDay: LocalDate = exportDay.plus(1, DateTimeUnit.DAY)
        every { localExportHistory.daysSinceLastExport(exportDay) } returns 0
        every { localExportHistory.daysSinceLastExport(nextDay) } returns 1

        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        assertEquals(LastExportUi.DaysAgo(0), vm.state.value.lastExport)

        today.value = nextDay
        advanceUntilIdle()

        assertEquals(LastExportUi.DaysAgo(1), vm.state.value.lastExport)
    }
}

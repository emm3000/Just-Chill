package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.profile.cloud.CloudCopyStatus
import com.emm.justchill.feature.profile.cloud.EarlierCopy
import com.emm.justchill.feature.profile.cloud.FakeBackupController
import com.emm.justchill.feature.profile.cloud.FakeBackupRepository
import com.emm.justchill.feature.profile.cloud.cloudCopyReaderOver
import com.emm.justchill.feature.profile.cloud.dec27
import com.emm.justchill.feature.profile.cloud.healthOf
import com.emm.justchill.feature.profile.cloud.madeOn
import com.emm.justchill.feature.profile.cloud.momentOn
import com.emm.justchill.feature.profile.identity.FakeAuthRepository
import com.emm.justchill.feature.profile.replace.PhoneFileWriter
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class ProfileViewModelCloudCopyTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val auth = FakeAuthRepository()
    private val controller = FakeBackupController()
    private val repository = FakeBackupRepository()

    @Test
    fun `the page follows the copy`() = runTest(testDispatcher) {
        controller.health.value = healthOf(madeOn(day = 27))
        val vm: ProfileViewModel = buildViewModel()
        assertEquals(CloudCopyStatus.Loading, vm.state.value.cloudCopy)

        advanceUntilIdle()

        assertEquals(CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = true), vm.state.value.cloudCopy)
    }

    @Test
    fun `a copy that failed is told here too`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()

        controller.health.value = healthOf(mark = null, failures = 1, reason = BackupFailureReason.Network)
        advanceUntilIdle()

        assertEquals(
            CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.NoRecord),
            vm.state.value.cloudCopy,
        )
    }

    @Test
    fun `a status that was not read is read again on coming back`() = runTest(testDispatcher) {
        controller.health.value = healthOf(madeOn(day = 23))
        repository.canReadChanges = false
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        assertEquals(CloudCopyStatus.Unreadable, vm.state.value.cloudCopy)

        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false))
        repository.canReadChanges = true
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))
        advanceUntilIdle()

        assertEquals(CloudCopyStatus.UpToDate(momentOn(day = 23), hasSomethingToCopy = true), vm.state.value.cloudCopy)
    }

    private val todayFlow = FakeTodayFlow(MutableStateFlow(dec27))

    private fun buildViewModel(): ProfileViewModel = ProfileViewModel(
        fileReader = mockk(),
        previewRestore = mockk(),
        restoreSnapshot = mockk(),
        backupController = controller,
        cloudCopyReader = cloudCopyReaderOver(auth = auth, controller = controller, repository = repository),
        backupAvailability = FakeBackupAvailability(isAvailable = true),
        exportTransactionsCsv = mockk(),
        themeSetting = HeldTheme(),
        phoneFileExport = PhoneFileExport(
            phoneFileWriter = PhoneFileWriter(
                backupRepository = repository,
                todayFlow = todayFlow,
                clock = mockk(),
                appVersion = "1.0.0",
            ),
            exportHistory = mockk { every { daysSinceLastExport(any()) } returns null },
            todayFlow = todayFlow,
        ),
        rows = ProfileRowsReader(
            todayFlow = todayFlow,
            monthlyLimitRepository = FakeMonthlyLimits(),
            categoryRepository = mockk { every { all() } returns flowOf(emptyList()) },
            accountRepository = ReadOnlyAccountRepository(),
            getSessionStatus = GetSessionStatusUseCase(auth),
        ),
        todayFlow = todayFlow,
    )
}

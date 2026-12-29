package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.cloudSnapshotTakenAt
import com.emm.justchill.feature.profile.cloud.CloudCopyStatus
import com.emm.justchill.feature.profile.cloud.FakeBackupController
import com.emm.justchill.feature.profile.cloud.FakeBackupRepository
import com.emm.justchill.feature.profile.cloud.cloudCopyReaderOver
import com.emm.justchill.feature.profile.cloud.copiesFromElsewhereOver
import com.emm.justchill.feature.profile.cloud.dec27
import com.emm.justchill.feature.profile.cloud.healthOf
import com.emm.justchill.feature.profile.cloud.madeOn
import com.emm.justchill.feature.profile.cloud.momentOn
import com.emm.justchill.feature.profile.identity.FakeAuthRepository
import com.emm.justchill.feature.profile.identity.ana
import com.emm.justchill.feature.profile.replace.PhoneFileWriter
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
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
    private val snapshots = FakeCloudSnapshots()

    @Test
    fun `the page follows the copy`() = runTest(testDispatcher) {
        controller.health.value = healthOf(madeOn(day = 27))
        val vm: ProfileViewModel = buildViewModel()
        assertEquals(CloudCopyStatus.Loading, vm.state.value.cloudCopy)

        vm.onIntent(ProfileIntent.PageResumed)
        advanceUntilIdle()

        assertEquals(CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = true), vm.state.value.cloudCopy)
    }

    @Test
    fun `the consent is the last step of signing in`() = runTest(testDispatcher) {
        auth.sessionStatus.value = SessionStatus.NotAuthenticated
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.BackFromSignIn)
        advanceUntilIdle()
        assertEquals(ProfileDialog.None, vm.state.value.dialog)
        auth.sessionStatus.value = ana
        advanceUntilIdle()

        assertEquals(ProfileDialog.CloudConsent, vm.state.value.dialog)
        assertEquals(emptyList(), controller.asked)
    }

    @Test
    fun `copies that another phone made are offered before the consent`() = runTest(testDispatcher) {
        snapshots.copies = listOf(cloudSnapshotTakenAt(LocalDateTime(2026, Month.DECEMBER, 26, 21, 40)))
        val vm: ProfileViewModel = buildViewModel()
        val effects: MutableList<ProfileEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect(effects::add) }
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.BackFromSignIn)
        advanceUntilIdle()

        assertEquals(listOf<ProfileEffect>(ProfileEffect.OfferCopies), effects)
        assertEquals(ProfileDialog.None, vm.state.value.dialog)
        assertEquals(emptyList(), controller.asked)
    }

    @Test
    fun `a sign-in abandoned here asks nothing once the page was left`() = runTest(testDispatcher) {
        auth.sessionStatus.value = SessionStatus.NotAuthenticated
        val vm: ProfileViewModel = buildViewModel()
        vm.onIntent(ProfileIntent.BackFromSignIn)
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false))
        auth.sessionStatus.value = ana
        advanceUntilIdle()

        assertEquals(CloudCopyStatus.ConsentPending, vm.state.value.cloudCopy)
        assertEquals(ProfileDialog.None, vm.state.value.dialog)
    }

    @Test
    fun `the consent never covers what is already open`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        vm.onIntent(ProfileIntent.ThemeClicked)

        vm.onIntent(ProfileIntent.BackFromSignIn)
        advanceUntilIdle()

        assertEquals(ProfileDialog.Theme, vm.state.value.dialog)
    }

    @Test
    fun `a page that opens while the copies are read leaves no consent behind`() = runTest(testDispatcher) {
        snapshots.listing = CompletableDeferred()
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(ProfileIntent.ConsentReviewed)
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.PageCovered)
        snapshots.listing.complete(Unit)
        advanceUntilIdle()

        assertEquals(ProfileDialog.None, vm.state.value.dialog)
        assertEquals(false, vm.state.value.isLookingForCopies)
    }

    @Test
    fun `a page that opens over the consent closes it`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(ProfileIntent.ConsentReviewed)
        advanceUntilIdle()
        assertEquals(ProfileDialog.CloudConsent, vm.state.value.dialog)

        vm.onIntent(ProfileIntent.PageCovered)

        assertEquals(ProfileDialog.None, vm.state.value.dialog)
    }

    @Test
    fun `a page that opens leaves a refused file to be read`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        val refused: ProfileDialog = ProfileDialog.FileRefused(RefusedFile.entries.first())
        vm.onIntent(ProfileIntent.FileRefused(RefusedFile.entries.first()))

        vm.onIntent(ProfileIntent.PageCovered)

        assertEquals(refused, vm.state.value.dialog)
    }

    @Test
    fun `answering not now uploads nothing, with its row still asking`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(ProfileIntent.ConsentReviewed)
        advanceUntilIdle()
        assertEquals(ProfileDialog.CloudConsent, vm.state.value.dialog)

        vm.onIntent(ProfileIntent.DialogDismissed)
        advanceUntilIdle()

        assertEquals(ProfileDialog.None, vm.state.value.dialog)
        assertEquals(CloudCopyStatus.ConsentPending, vm.state.value.cloudCopy)
        assertEquals(emptyList(), controller.asked)
    }

    @Test
    fun `giving the consent makes the first copy`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(ProfileIntent.ConsentReviewed)
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.ConsentGiven)
        advanceUntilIdle()

        assertEquals(ProfileDialog.None, vm.state.value.dialog)
        assertEquals(listOf("consent and copy"), controller.asked)
    }

    @Test
    fun `a consent given during another operation is kept without starting a copy`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        controller.isBackingUp.value = true
        advanceUntilIdle()
        assertEquals(ProfileOp.BackingUp, vm.state.value.op)

        vm.onIntent(ProfileIntent.ConsentGiven)

        assertEquals(listOf("consent"), controller.asked)
    }

    @Test
    fun `a session that ends closes the consent`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(ProfileIntent.ConsentReviewed)
        advanceUntilIdle()

        auth.sessionStatus.value = SessionStatus.NotAuthenticated
        advanceUntilIdle()

        assertEquals(ProfileDialog.None, vm.state.value.dialog)
    }

    @Test
    fun `a status that was not read is read again`() = runTest(testDispatcher) {
        controller.health.value = healthOf(madeOn(day = 23))
        repository.canReadChanges = false
        val vm: ProfileViewModel = buildViewModel()
        vm.onIntent(ProfileIntent.PageResumed)
        advanceUntilIdle()
        assertEquals(CloudCopyStatus.Unreadable, vm.state.value.cloudCopy)

        repository.canReadChanges = true
        vm.onIntent(ProfileIntent.CloudCopyReadAgain)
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
        hasCopiesFromElsewhere = copiesFromElsewhereOver(auth, controller, snapshots),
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

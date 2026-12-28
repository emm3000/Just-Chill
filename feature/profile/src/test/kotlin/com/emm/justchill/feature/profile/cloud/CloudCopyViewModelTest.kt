package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.profile.identity.FakeAuthRepository
import com.emm.justchill.feature.profile.identity.SessionUiState
import com.emm.justchill.feature.profile.identity.ana
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudCopyViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val auth = FakeAuthRepository()
    private val controller = FakeBackupController()
    private val repository = FakeBackupRepository()

    @Test
    fun `the page says where the copy stays`() = runTest(testDispatcher) {
        controller.health.value = healthOf(madeOn(day = 27))
        val vm: CloudCopyViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals(SessionUiState.SignedIn("ana@example.com"), vm.state.value.session)
        assertTrue(vm.state.value.hasDestination)
    }

    @Test
    fun `before the consent no destination is claimed`() = runTest(testDispatcher) {
        val vm: CloudCopyViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals(CloudCopyStatus.ConsentPending, vm.state.value.status)
        assertFalse(vm.state.value.hasDestination)
    }

    @Test
    fun `the button asks for a manual copy`() = runTest(testDispatcher) {
        controller.health.value = healthOf(madeOn(day = 27))
        val vm: CloudCopyViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(CloudCopyIntent.CopyClicked)

        assertEquals(listOf("manual copy"), controller.asked)
    }

    @Test
    fun `the consent is asked right after signing in from the page`() = runTest(testDispatcher) {
        auth.sessionStatus.value = SessionStatus.NotAuthenticated
        val vm: CloudCopyViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(CloudCopyIntent.BackFromSignIn)
        advanceUntilIdle()
        assertFalse(vm.state.value.isAskingConsent)
        auth.sessionStatus.value = ana
        advanceUntilIdle()

        assertTrue(vm.state.value.isAskingConsent)
        assertEquals(emptyList(), controller.asked)
    }

    @Test
    fun `an account that already gave the consent is not asked again`() = runTest(testDispatcher) {
        controller.health.value = healthOf(madeOn(day = 27))
        val vm: CloudCopyViewModel = buildViewModel()

        vm.onIntent(CloudCopyIntent.BackFromSignIn)
        advanceUntilIdle()

        assertFalse(vm.state.value.isAskingConsent)
    }

    @Test
    fun `giving the consent makes the first copy`() = runTest(testDispatcher) {
        val vm: CloudCopyViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(CloudCopyIntent.ConsentReviewed)
        assertTrue(vm.state.value.isAskingConsent)

        vm.onIntent(CloudCopyIntent.ConsentGiven)
        advanceUntilIdle()

        assertFalse(vm.state.value.isAskingConsent)
        assertEquals(listOf("consent and copy"), controller.asked)
        assertEquals(CloudCopyStatus.NotMadeYet, vm.state.value.status)
    }

    @Test
    fun `postponing the consent uploads nothing`() = runTest(testDispatcher) {
        val vm: CloudCopyViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(CloudCopyIntent.ConsentReviewed)

        vm.onIntent(CloudCopyIntent.ConsentPostponed)
        advanceUntilIdle()

        assertFalse(vm.state.value.isAskingConsent)
        assertEquals(CloudCopyStatus.ConsentPending, vm.state.value.status)
        assertEquals(emptyList(), controller.asked)
    }

    @Test
    fun `a session that ends takes its question with it`() = runTest(testDispatcher) {
        val vm: CloudCopyViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(CloudCopyIntent.ConsentReviewed)

        controller.health.value = BackupHealth.None
        auth.sessionStatus.value = SessionStatus.NotAuthenticated
        advanceUntilIdle()

        assertFalse(vm.state.value.isAskingConsent)
    }

    @Test
    fun `a status that was not read is read again`() = runTest(testDispatcher) {
        controller.health.value = healthOf(madeOn(day = 23))
        repository.canReadChanges = false
        val vm: CloudCopyViewModel = buildViewModel()
        advanceUntilIdle()
        assertEquals(CloudCopyStatus.Unreadable, vm.state.value.status)

        repository.canReadChanges = true
        vm.onIntent(CloudCopyIntent.ReadAgainClicked)
        advanceUntilIdle()

        assertEquals(CloudCopyStatus.UpToDate(momentOn(day = 23), hasSomethingToCopy = true), vm.state.value.status)
    }

    private fun buildViewModel(): CloudCopyViewModel = CloudCopyViewModel(
        getSessionStatus = GetSessionStatusUseCase(auth),
        cloudCopyReader = cloudCopyReaderOver(auth = auth, controller = controller, repository = repository),
        backupController = controller,
    )
}

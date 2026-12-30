package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.cloudSnapshotTakenAt
import com.emm.justchill.feature.profile.identity.FakeAuthRepository
import com.emm.justchill.feature.profile.identity.SessionUiState
import com.emm.justchill.feature.profile.identity.ana
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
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
    private val snapshots = FakeCloudSnapshots()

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
    fun `a copy that ends well is told by the page, also to who left it and came back`() = runTest(testDispatcher) {
        val upToDate: CloudCopyStatus = CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = true)

        assertEquals(listOf(upToDate, upToDate), toldBeforeAndAfterComingBack(healthOf(madeOn(day = 27))))
    }

    @Test
    fun `a copy that fails is told by the page, also to who left it and came back`() = runTest(testDispatcher) {
        val failed: CloudCopyStatus = CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.NoRecord)

        assertEquals(
            listOf(failed, failed),
            toldBeforeAndAfterComingBack(
                healthOf(mark = null, failures = 1, reason = BackupFailureReason.Network),
            ),
        )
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
    fun `copies that another phone made are offered before the consent`() = runTest(testDispatcher) {
        auth.sessionStatus.value = SessionStatus.NotAuthenticated
        snapshots.copies = listOf(aCopy)
        val vm: CloudCopyViewModel = buildViewModel()
        val effects: List<CloudCopyEffect> = recordedEffects(vm)

        vm.onIntent(CloudCopyIntent.BackFromSignIn)
        auth.sessionStatus.value = ana
        advanceUntilIdle()

        assertEquals(listOf<CloudCopyEffect>(CloudCopyEffect.OfferCopies), effects)
        assertFalse(vm.state.value.isAskingConsent)
        assertEquals(emptyList(), controller.asked)
    }

    @Test
    fun `reviewing a pending consent offers the copies too`() = runTest(testDispatcher) {
        snapshots.copies = listOf(aCopy)
        val vm: CloudCopyViewModel = buildViewModel()
        val effects: List<CloudCopyEffect> = recordedEffects(vm)

        vm.onIntent(CloudCopyIntent.ConsentReviewed)
        advanceUntilIdle()

        assertEquals(listOf<CloudCopyEffect>(CloudCopyEffect.OfferCopies), effects)
        assertFalse(vm.state.value.isAskingConsent)
    }

    @Test
    fun `an account whose copies could not be read is not taken for an empty one`() = runTest(testDispatcher) {
        snapshots.listFailure = DomainException.NetworkUnavailable(IllegalStateException("offline"))
        val vm: CloudCopyViewModel = buildViewModel()
        val effects: List<CloudCopyEffect> = recordedEffects(vm)

        vm.onIntent(CloudCopyIntent.ConsentReviewed)
        advanceUntilIdle()

        assertEquals(listOf<CloudCopyEffect>(CloudCopyEffect.OfferCopies), effects)
        assertFalse(vm.state.value.isAskingConsent)
        assertFalse(vm.state.value.isLookingForCopies)
    }

    @Test
    fun `the page is busy while it looks for copies`() = runTest(testDispatcher) {
        snapshots.listing = CompletableDeferred()
        val vm: CloudCopyViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(CloudCopyIntent.ConsentReviewed)
        advanceUntilIdle()
        val isBusyMeanwhile: Boolean = vm.state.value.isLookingForCopies
        snapshots.listing.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(true, false), listOf(isBusyMeanwhile, vm.state.value.isLookingForCopies))
    }

    @Test
    fun `giving the consent makes the first copy`() = runTest(testDispatcher) {
        val vm: CloudCopyViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(CloudCopyIntent.ConsentReviewed)
        advanceUntilIdle()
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
        advanceUntilIdle()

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
        advanceUntilIdle()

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

    private fun TestScope.toldBeforeAndAfterComingBack(end: BackupHealth): List<CloudCopyStatus> {
        controller.health.value = healthOf(mark = null)
        val open: CloudCopyViewModel = buildViewModel()
        controller.isBackingUp.value = true
        advanceUntilIdle()
        assertEquals(CloudCopyStatus.Uploading, open.state.value.status)

        controller.health.value = end
        controller.isBackingUp.value = false
        advanceUntilIdle()
        val openedAgain: CloudCopyViewModel = buildViewModel()
        advanceUntilIdle()

        return listOf(open.state.value.status, openedAgain.state.value.status)
    }

    private fun TestScope.recordedEffects(vm: CloudCopyViewModel): List<CloudCopyEffect> {
        val effects: MutableList<CloudCopyEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect(effects::add) }
        advanceUntilIdle()
        return effects
    }

    private fun buildViewModel(): CloudCopyViewModel = CloudCopyViewModel(
        getSessionStatus = GetSessionStatusUseCase(auth),
        cloudCopyReader = cloudCopyReaderOver(auth = auth, controller = controller, repository = repository),
        backupController = controller,
        hasCopiesFromElsewhere = copiesFromElsewhereOver(auth, controller, snapshots),
    )
}

private val aCopy: CloudSnapshot = cloudSnapshotTakenAt(LocalDateTime(2026, Month.DECEMBER, 26, 21, 40))

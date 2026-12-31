package com.emm.justchill.feature.profile.drive

import android.app.PendingIntent
import androidx.lifecycle.viewModelScope
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.EMPTY_LEDGER
import com.emm.justchill.core.testing.FakeDriveCopies
import com.emm.justchill.core.testing.FakeDriveCopyMemory
import com.emm.justchill.core.testing.FakeSnapshotStore
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.profile.drive.DriveCopyIntent.ConnectClicked
import com.emm.justchill.feature.profile.drive.DriveCopyIntent.CopyNowClicked
import com.emm.justchill.feature.profile.drive.DriveCopyIntent.DeleteClicked
import com.emm.justchill.feature.profile.drive.DriveCopyIntent.DeletionConfirmed
import com.emm.justchill.feature.profile.drive.DriveCopyIntent.DeletionDismissed
import com.emm.justchill.feature.profile.drive.DriveCopyIntent.GoogleClosed
import com.emm.justchill.feature.profile.drive.DriveCopyIntent.RetryClicked
import com.emm.justchill.feature.profile.drive.DriveCopyIntent.ScreenShown
import com.emm.justchill.feature.profile.drive.DriveCopyIntent.TurnOffClicked
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZoneContext
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val LAST_COPY: String = "30 dic, 21:40"

class DriveCopyViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val memory = FakeDriveCopyMemory()
    private val drive = FakeDriveCopies()
    private val copier = FakeLedgerCopier(memory, drive)
    private val googleScreen: PendingIntent = mockk()
    private val google = FakeGoogleDriveAccess(googleScreen)
    private val seeds = LedgerSeeds(listOf(LedgerSeed(emptySet(), emptySet())))
    private val yape = Account(AccountId("yape"), "Yape", AccountType.Wallet)
    private val ledger = FakeSnapshotStore(EMPTY_LEDGER.copy(accounts = listOf(yape)))

    private val upToDate = DriveCopyPage.Waiting(LAST_COPY, isUpToDate = true, failure = null)
    private val neverCopied = DriveCopyPage.Waiting(lastCopy = null, isUpToDate = false, failure = null)
    private val noNetwork = DomainException.NoNetwork(IOException())

    @Test
    fun `connecting with the permission already given turns copies on and makes the first one`() =
        runTest(testDispatcher) {
            google.isGiven = true
            val vm: DriveCopyViewModel = openPage()
            assertEquals(DriveCopyPage.Off, vm.state.value.page)

            vm.send(ConnectClicked)

            assertTrue(memory.isOn)
            assertEquals(DriveCopyUiState(page = upToDate), vm.state.value)
        }

    @Test
    fun `connecting without the permission opens the screen of Google and turns nothing on`() =
        runTest(testDispatcher) {
            val vm: DriveCopyViewModel = openPage()
            val effects: List<DriveCopyEffect> = recordEffects(vm)

            vm.send(ConnectClicked)

            assertEquals(listOf<DriveCopyEffect>(DriveCopyEffect.OpenGoogle(googleScreen)), effects)
            assertEquals(DriveCopyUiState(page = DriveCopyPage.Off, isConnecting = true), vm.state.value)
            assertFalse(memory.isOn)
        }

    @Test
    fun `coming back without the permission leaves the page as it was`() = runTest(testDispatcher) {
        val vm: DriveCopyViewModel = openPage()
        val effects: List<DriveCopyEffect> = recordEffects(vm)
        vm.send(ConnectClicked)

        vm.send(GoogleClosed)

        assertEquals(DriveCopyUiState(page = DriveCopyPage.Off), vm.state.value)
        assertFalse(memory.isOn)
        assertEquals(1, effects.size)
    }

    @Test
    fun `coming back with the permission to an app that had died turns copies on and makes the first one`() =
        runTest(testDispatcher) {
            openPage().send(ConnectClicked)
            google.isGiven = true

            val afterTheDeath: DriveCopyViewModel = openPage()
            afterTheDeath.send(GoogleClosed)

            assertTrue(memory.isOn)
            assertEquals(1, copier.copyCount)
            assertEquals(upToDate, afterTheDeath.state.value.page)
        }

    @Test
    fun `a Google that does not answer is told and leaves the button ready`() = runTest(testDispatcher) {
        google.failure = noNetwork
        val vm: DriveCopyViewModel = openPage()
        val effects: List<DriveCopyEffect> = recordEffects(vm)

        vm.send(ConnectClicked)

        assertEquals(listOf<DriveCopyEffect>(DriveCopyEffect.TellGoogleFailed(noNetwork)), effects)
        assertEquals(DriveCopyUiState(page = DriveCopyPage.Off), vm.state.value)
    }

    @Test
    fun `with a ledger nobody has touched there is nothing to keep and nothing is copied`() = runTest(testDispatcher) {
        ledger.ledger = EMPTY_LEDGER
        copier.isPending = false
        google.isGiven = true
        val vm: DriveCopyViewModel = openPage()

        vm.send(ConnectClicked)

        assertEquals(DriveCopyPage.NothingToKeep(lastCopy = null), vm.state.value.page)
        assertEquals(0, copier.copyCount)
    }

    @Test
    fun `a change that waits is never up to date`() = runTest(testDispatcher) {
        copiesAreOnWithOneMade()
        val vm: DriveCopyViewModel = openPage()
        assertEquals(upToDate, vm.state.value.page)

        copier.isPending = true
        vm.send(ScreenShown)

        assertEquals(upToDate.copy(isUpToDate = false), vm.state.value.page)
    }

    @Test
    fun `a copy asked by hand is seen going up until it ends`() = runTest(testDispatcher) {
        memory.turnOn()
        copier.upload = CompletableDeferred()
        val vm: DriveCopyViewModel = openPage()
        assertEquals(neverCopied, vm.state.value.page)

        vm.send(CopyNowClicked)
        assertEquals(DriveCopyPage.Copying(lastCopy = null), vm.state.value.page)

        copier.upload.complete(Unit)
        runCurrent()
        assertEquals(upToDate, vm.state.value.page)
    }

    @Test
    fun `a copy that fails says why and whether something is missing`() = runTest(testDispatcher) {
        copiesAreOnWithOneMade()
        copier.uploadFailure = noNetwork to DriveCopyFailure.NoNetwork
        val vm: DriveCopyViewModel = openPage()

        vm.send(CopyNowClicked)
        assertEquals(upToDate.copy(failure = DriveCopyFailure.NoNetwork), vm.state.value.page)

        copier.isPending = true
        vm.send(CopyNowClicked)
        assertEquals(
            DriveCopyPage.Waiting(LAST_COPY, isUpToDate = false, failure = DriveCopyFailure.NoNetwork),
            vm.state.value.page,
        )
    }

    @Test
    fun `a copy that the app sends by itself is seen going up and ending`() = runTest(testDispatcher) {
        memory.turnOn()
        copier.upload = CompletableDeferred()
        val vm: DriveCopyViewModel = openPage()

        val byItself: Job = launch { copier.copyIfPending() }
        runCurrent()
        assertEquals(DriveCopyPage.Copying(lastCopy = null), vm.state.value.page)

        copier.upload.complete(Unit)
        byItself.join()
        runCurrent()
        assertEquals(upToDate, vm.state.value.page)
    }

    @Test
    fun `leaving the page does not cut the copy that goes up`() = runTest(testDispatcher) {
        memory.turnOn()
        copier.upload = CompletableDeferred()
        val vm: DriveCopyViewModel = openPage()
        vm.send(CopyNowClicked)

        vm.viewModelScope.cancel()
        copier.upload.complete(Unit)
        runCurrent()

        assertEquals(1, copier.copyCount)
    }

    @Test
    fun `turning copies off is told and deletes nothing`() = runTest(testDispatcher) {
        copiesAreOnWithOneMade()
        val vm: DriveCopyViewModel = openPage()
        val effects: List<DriveCopyEffect> = recordEffects(vm)

        vm.send(TurnOffClicked)

        assertFalse(memory.isOn)
        assertEquals(DriveCopyPage.Off, vm.state.value.page)
        assertEquals(listOf<DriveCopyEffect>(DriveCopyEffect.TellTurnedOff), effects)
        assertEquals(1, drive.names.size)
    }

    @Test
    fun `deleting asks first, with how many there are`() = runTest(testDispatcher) {
        copiesAreOnWithOneMade()
        drive.save("another-phone.json.gz", byteArrayOf())
        val vm: DriveCopyViewModel = openPage()

        vm.send(DeleteClicked)
        assertEquals(DriveCopyDeletion(copyCount = 2), vm.state.value.deletion)

        vm.send(DeletionDismissed)
        assertNull(vm.state.value.deletion)
        assertEquals(2, drive.names.size)
    }

    @Test
    fun `a confirmed deletion leaves no copy and copies off, and says it`() = runTest(testDispatcher) {
        copiesAreOnWithOneMade()
        val vm: DriveCopyViewModel = openPage()
        val effects: List<DriveCopyEffect> = recordEffects(vm)
        vm.send(DeleteClicked)

        vm.send(DeletionConfirmed)

        assertEquals(emptyList(), drive.names)
        assertEquals(DriveCopyUiState(page = DriveCopyPage.Off), vm.state.value)
        assertEquals(listOf<DriveCopyEffect>(DriveCopyEffect.TellCopiesDeleted), effects)
    }

    @Test
    fun `a deletion that stops half way keeps the question open over a page with copies off`() =
        runTest(testDispatcher) {
            copiesAreOnWithOneMade()
            val vm: DriveCopyViewModel = openPage()
            vm.send(DeleteClicked)
            drive.deleteFailure = noNetwork

            vm.send(DeletionConfirmed)

            val whatIsLeft: String = "No terminamos: las que faltan siguen en tu Drive. " +
                "No hay internet. Revisa tu conexión y prueba otra vez"
            assertEquals(
                DriveCopyUiState(
                    page = DriveCopyPage.Off,
                    deletion = DriveCopyDeletion(copyCount = 1, failure = whatIsLeft),
                ),
                vm.state.value,
            )
        }

    @Test
    fun `leaving the page does not cut a deletion`() = runTest(testDispatcher) {
        copiesAreOnWithOneMade()
        val google: CompletableDeferred<Unit> = CompletableDeferred()
        drive.beforeDeleting = { google.await() }
        val vm: DriveCopyViewModel = openPage()
        vm.send(DeleteClicked)
        vm.send(DeletionConfirmed)

        vm.viewModelScope.cancel()
        google.complete(Unit)
        runCurrent()

        assertEquals(emptyList(), drive.names)
        assertFalse(memory.isOn)
    }

    @Test
    fun `with no copies in Drive nothing is asked`() = runTest(testDispatcher) {
        memory.turnOn()
        val vm: DriveCopyViewModel = openPage()
        val effects: List<DriveCopyEffect> = recordEffects(vm)

        vm.send(DeleteClicked)

        assertEquals(DriveCopyUiState(page = neverCopied), vm.state.value)
        assertEquals(listOf<DriveCopyEffect>(DriveCopyEffect.TellNoCopies), effects)
    }

    @Test
    fun `a Drive that is found empty leaves the changes still to be kept`() = runTest(testDispatcher) {
        copiesAreOnWithOneMade()
        drive.all().forEach { copy: DriveCopy -> drive.delete(copy) }
        val vm: DriveCopyViewModel = openPage()
        assertEquals(upToDate, vm.state.value.page)

        vm.send(DeleteClicked)

        assertEquals(neverCopied, vm.state.value.page)
        assertTrue(copier.isCopyPending())
    }

    @Test
    fun `an access that is found lost while deleting offers to connect again`() = runTest(testDispatcher) {
        copiesAreOnWithOneMade()
        val accessLost = DomainException.DriveAccessLost()
        drive.listFailure = accessLost
        val vm: DriveCopyViewModel = openPage()
        val effects: List<DriveCopyEffect> = recordEffects(vm)

        vm.send(DeleteClicked)

        assertEquals(DriveCopyUiState(page = upToDate.copy(failure = DriveCopyFailure.AccessLost)), vm.state.value)
        assertEquals(listOf<DriveCopyEffect>(DriveCopyEffect.TellGoogleFailed(accessLost)), effects)
    }

    @Test
    fun `a ledger that cannot be read says nothing about the copies until it can`() = runTest(testDispatcher) {
        copiesAreOnWithOneMade()
        copier.readFailure = DomainException.DatabaseReadError(IOException(), isDefect = false)
        val vm: DriveCopyViewModel = openPage()
        assertEquals(DriveCopyPage.Unreadable, vm.state.value.page)

        copier.readFailure = null
        vm.send(RetryClicked)

        assertEquals(upToDate, vm.state.value.page)
    }

    private suspend fun copiesAreOnWithOneMade() {
        memory.turnOn()
        memory.recordCopy(FakeLedgerCopier.READ_AT)
        copier.isPending = false
        drive.save("this-phone.json.gz", byteArrayOf())
    }

    private fun TestScope.openPage(): DriveCopyViewModel {
        val vm = DriveCopyViewModel(
            memory = memory,
            copier = copier,
            copies = drive,
            isUntouched = CheckUntouchedLedgerUseCase(ledger, seeds),
            google = google,
            todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, 12, 30))),
            zone = TimeZoneContext.System.get("America/Lima"),
            scopeThatOutlivesThePage = CoroutineScope(SupervisorJob() + testDispatcher),
        )
        vm.onIntent(ScreenShown)
        runCurrent()
        return vm
    }

    context(test: TestScope)
    private fun DriveCopyViewModel.send(intent: DriveCopyIntent) {
        onIntent(intent)
        test.runCurrent()
    }

    private fun TestScope.recordEffects(vm: DriveCopyViewModel): List<DriveCopyEffect> {
        val effects: MutableList<DriveCopyEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect(effects::add) }
        return effects
    }
}

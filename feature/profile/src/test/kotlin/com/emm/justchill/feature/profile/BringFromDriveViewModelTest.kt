package com.emm.justchill.feature.profile

import android.app.PendingIntent
import com.emm.justchill.core.domain.shared.backup.CopySource
import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeDriveCopies
import com.emm.justchill.core.testing.FakeDriveCopyMemory
import com.emm.justchill.core.testing.FakeSnapshotStore
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.profile.drive.DriveCopyCatalog
import com.emm.justchill.feature.profile.drive.DriveSearch
import com.emm.justchill.feature.profile.drive.FakeGoogleDriveAccess
import com.emm.justchill.feature.profile.drive.ListedDriveCopy
import com.emm.justchill.feature.profile.replace.LandedCopy
import com.emm.justchill.feature.profile.replace.ledgerOf
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class BringFromDriveViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val phone: LocalSnapshot = ledgerOf("here")
    private val ledgerInTheCopy: LocalSnapshot = ledgerOf("x", "y")
    private val store = FakeSnapshotStore(phone)
    private val memory = FakeDriveCopyMemory("this-phone")
    private val drive = FakeDriveCopies()
    private val googleScreen: PendingIntent = mockk()
    private val google = FakeGoogleDriveAccess(googleScreen)
    private val noNetwork = DomainException.NoNetwork(IOException())
    private val effects: MutableList<BringCopyEffect> = mutableListOf()
    private var opening: CompletableDeferred<Unit> = CompletableDeferred(Unit)
    private var openingFailure: DomainException? = null
    private var opened: SnapshotFile = SnapshotFile.Copy(
        DatedSnapshot(Instant.parse("2026-12-15T21:40:00Z"), ledgerInTheCopy, unreadRows = 0),
    )

    @Test
    fun `Drive is offered only where copies are available`() {
        assertTrue(buildViewModel(isAvailable = true).state.value.isDriveOffered)
        assertFalse(buildViewModel(isAvailable = false).state.value.isDriveOffered)
    }

    @Test
    fun `with the permission given Drive shows its copies`() = runTest(testDispatcher) {
        google.isGiven = true
        val copy: DriveCopy = keepOneCopy()
        val vm: BringCopyViewModel = recordedViewModel()

        vm.send(BringCopyIntent.SearchDriveClicked)

        assertEquals(foundOnly(copy), vm.state.value)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `without the permission the screen of Google opens and Drive is not read`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = recordedViewModel()

        vm.send(BringCopyIntent.SearchDriveClicked)

        assertEquals(listOf<BringCopyEffect>(BringCopyEffect.OpenGoogle(googleScreen)), effects)
        assertTrue(vm.state.value.isSearchingDrive)
        assertEquals(0, drive.requestCount)
    }

    @Test
    fun `coming back without the permission leaves the page as it was`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = recordedViewModel()
        val before: BringCopyUiState = vm.state.value
        vm.send(BringCopyIntent.SearchDriveClicked)

        vm.send(BringCopyIntent.GoogleClosed)

        assertEquals(before, vm.state.value)
        assertEquals(1, effects.size)
        assertFalse(memory.isOn)
    }

    @Test
    fun `coming back with the permission to an app that had died shows the copies`() = runTest(testDispatcher) {
        val copy: DriveCopy = keepOneCopy()
        recordedViewModel().send(BringCopyIntent.SearchDriveClicked)
        google.isGiven = true

        val afterTheDeath: BringCopyViewModel = recordedViewModel()
        afterTheDeath.send(BringCopyIntent.GoogleClosed)

        assertEquals(foundOnly(copy), afterTheDeath.state.value)
    }

    @Test
    fun `a Drive that cannot be read says why until it can`() = runTest(testDispatcher) {
        google.isGiven = true
        val copy: DriveCopy = keepOneCopy()
        drive.listFailure = noNetwork
        val vm: BringCopyViewModel = recordedViewModel()

        vm.send(BringCopyIntent.SearchDriveClicked)
        assertEquals(failedWith(noNetwork), vm.state.value)

        drive.listFailure = null
        vm.send(BringCopyIntent.SearchDriveClicked)
        assertEquals(foundOnly(copy), vm.state.value)
    }

    @Test
    fun `a Google that does not answer says why`() = runTest(testDispatcher) {
        google.failure = noNetwork
        val vm: BringCopyViewModel = recordedViewModel()

        vm.send(BringCopyIntent.SearchDriveClicked)

        assertEquals(failedWith(noNetwork), vm.state.value)
    }

    @Test
    fun `the chosen copy asks before it replaces, and turns nothing on yet`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = recordedViewModel()

        vm.send(BringCopyIntent.DriveCopyChosen(keepOneCopy()))

        assertIs<BringCopySheet.Replace>(vm.state.value.sheet)
        assertEquals(phone, store.ledger)
        assertFalse(memory.isOn)
    }

    @Test
    fun `closing the question replaces nothing and leaves copies off`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = recordedViewModel()
        vm.send(BringCopyIntent.DriveCopyChosen(keepOneCopy()))

        vm.send(BringCopyIntent.SheetDismissed)

        assertEquals(phone, store.ledger)
        assertFalse(memory.isOn)
    }

    @Test
    fun `confirming replaces the phone, turns copies on and says it came from Drive`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = recordedViewModel()
        vm.send(BringCopyIntent.DriveCopyChosen(keepOneCopy()))

        vm.send(BringCopyIntent.ReplaceConfirmed)

        assertEquals(ledgerInTheCopy, store.ledger)
        assertTrue(memory.isOn)
        assertEquals(listOf<BringCopyEffect>(landedFromDrive), effects)
    }

    @Test
    fun `a copy that landed leaves no trace of an access that was lost`() = runTest(testDispatcher) {
        memory.recordFailure(DriveCopyFailure.AccessLost)
        val vm: BringCopyViewModel = recordedViewModel()
        vm.send(BringCopyIntent.DriveCopyChosen(keepOneCopy()))

        vm.send(BringCopyIntent.ReplaceConfirmed)

        assertNull(memory.lastFailure)
    }

    @Test
    fun `a replacement that fails leaves copies off`() = runTest(testDispatcher) {
        store.restoreFailure = DomainException.DatabaseError(IOException(), isDefect = false)
        val vm: BringCopyViewModel = recordedViewModel()
        vm.send(BringCopyIntent.DriveCopyChosen(keepOneCopy()))

        vm.send(BringCopyIntent.ReplaceConfirmed)

        assertEquals(phone, store.ledger)
        assertFalse(memory.isOn)
    }

    @Test
    fun `the chosen copy is the one said to be on its way`() = runTest(testDispatcher) {
        opening = CompletableDeferred()
        val copy: DriveCopy = keepOneCopy()
        val vm: BringCopyViewModel = recordedViewModel()

        vm.send(BringCopyIntent.DriveCopyChosen(copy))
        assertEquals(copy, vm.state.value.driveCopyOnItsWay)
        assertTrue(vm.state.value.isBringing)

        opening.complete(Unit)
        advanceUntilIdle()
        assertNull(vm.state.value.driveCopyOnItsWay)
        assertFalse(vm.state.value.isBringing)
    }

    @Test
    fun `a copy that does not arrive says why and leaves the list`() = runTest(testDispatcher) {
        google.isGiven = true
        val copy: DriveCopy = keepOneCopy()
        openingFailure = noNetwork
        val vm: BringCopyViewModel = recordedViewModel()
        vm.send(BringCopyIntent.SearchDriveClicked)

        vm.send(BringCopyIntent.DriveCopyChosen(copy))

        assertEquals(listOf<BringCopyEffect>(BringCopyEffect.TellGoogleFailed(noNetwork)), effects)
        assertEquals(foundOnly(copy), vm.state.value)
        assertEquals(phone, store.ledger)
    }

    @Test
    fun `a copy that does not open is refused as one from Drive`() = runTest(testDispatcher) {
        opened = SnapshotFile.Damaged
        val vm: BringCopyViewModel = recordedViewModel()

        vm.send(BringCopyIntent.DriveCopyChosen(keepOneCopy()))

        assertEquals(BringCopySheet.FileRefused(RefusedFile.Damaged, CopySource.Drive), vm.state.value.sheet)
        assertEquals(phone, store.ledger)
    }

    private suspend fun keepOneCopy(): DriveCopy {
        drive.save("another-phone-2026-12-15T21:40:00Z.json.gz", byteArrayOf())
        return drive.all().single()
    }

    private fun foundOnly(copy: DriveCopy): BringCopyUiState {
        val listed = ListedDriveCopy(copy, "15 dic, 21:40", isFromThisPhone = false)
        return BringCopyUiState(isDriveOffered = true, driveSearch = DriveSearch.Done(listOf(listed)))
    }

    private fun failedWith(failure: DomainException): BringCopyUiState =
        BringCopyUiState(isDriveOffered = true, driveSearch = DriveSearch.Failed(failure))

    private fun BringCopyViewModel.send(intent: BringCopyIntent) {
        onIntent(intent)
        testDispatcher.scheduler.advanceUntilIdle()
    }

    private fun TestScope.recordedViewModel(): BringCopyViewModel {
        val vm: BringCopyViewModel = buildViewModel(isAvailable = true)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect(effects::add) }
        return vm
    }

    private fun buildViewModel(isAvailable: Boolean): BringCopyViewModel {
        val todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.DECEMBER, 28)))
        val previewRestore = PreviewRestoreUseCase(
            liveLedger = store,
            seeds = LedgerSeeds(listOf(LedgerSeed(accounts = emptySet(), categories = emptySet()))),
            timeZone = TimeZone.UTC,
            comparing = Dispatchers.Unconfined,
        )
        return BringCopyViewModel(
            fileReader = { error("No file is brought here") },
            driveCopyReader = {
                opening.await()
                openingFailure?.let { failure: DomainException -> throw failure }
                opened
            },
            previewRestore = previewRestore,
            restoreSnapshot = RestoreSnapshotUseCase(previewRestore, store, memory),
            phoneFileExport = mockk(),
            google = google,
            driveCatalog = DriveCopyCatalog(drive, memory, todayFlow, TimeZone.UTC),
            availability = FakeBackupAvailability(isAvailable),
            todayFlow = todayFlow,
        )
    }

    private companion object {
        val landedFromDrive: BringCopyEffect = BringCopyEffect.CopyLanded(
            LandedCopy(
                copyDay = LocalDate(2026, Month.DECEMBER, 15),
                today = LocalDate(2026, Month.DECEMBER, 28),
                movements = 2,
                debts = 0,
                source = CopySource.Drive,
            ),
        )
    }
}

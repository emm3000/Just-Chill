package com.emm.justchill.feature.profile

import androidx.lifecycle.ViewModelStore
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.RestorePreview
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeSnapshotStore
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.profile.replace.LandedCopy
import com.emm.justchill.feature.profile.replace.PhoneFileWriter
import com.emm.justchill.feature.profile.replace.ReplaceFailure
import com.emm.justchill.feature.profile.replace.ReplaceQuestion
import com.emm.justchill.feature.profile.replace.ReplaceStep
import com.emm.justchill.feature.profile.replace.ledgerOf
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class BringCopyViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val phone: LocalSnapshot = ledgerOf("both", "here")
    private val phoneWithAnotherAmount: LocalSnapshot =
        phone.copy(transactions = phone.transactions.map { it.copy(amount = Money(990L)) })
    private val copy: LocalSnapshot = ledgerOf("both", "x", "y")
    private val store = FakeSnapshotStore(phone)
    private var file: SnapshotFile =
        SnapshotFile.Copy(DatedSnapshot(Instant.parse("2026-12-15T21:40:00Z"), copy, unreadRows = 0))
    private var fileRead: CompletableDeferred<Unit> = CompletableDeferred(Unit)
    private var exportedJson: CompletableDeferred<String> = CompletableDeferred("{}")

    private val isBackingUpFlow: MutableStateFlow<Boolean> = MutableStateFlow(false)
    private val backupController: BackupController = mockk { every { isBackingUp } returns isBackingUpFlow }
    private val backupRepository: BackupRepository = mockk {
        coEvery { exportToJson(any(), any()) } coAnswers { exportedJson.await() }
    }
    private val exportHistory: ExportHistory = mockk(relaxed = true) {
        every { daysSinceLastExport(any()) } returns null
    }
    private val fixedClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }
    private val effects: MutableList<BringCopyEffect> = mutableListOf()

    @Test
    fun `asking for a copy opens the picker of the phone at once`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = recordedViewModel()

        vm.onIntent(BringCopyIntent.ChooseFileClicked)
        advanceUntilIdle()

        assertEquals(listOf<BringCopyEffect>(BringCopyEffect.PickFile), effects)
        assertEquals(BringCopySheet.None, vm.state.value.sheet)
    }

    @Test
    fun `a copy is not asked for while an operation runs`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = recordedViewModel()
        isBackingUpFlow.value = true
        advanceUntilIdle()

        vm.onIntent(BringCopyIntent.ChooseFileClicked)
        advanceUntilIdle()

        assertEquals(listOf<BringCopyEffect>(BringCopyEffect.Notify(ProfileMessage.OperationInProgress)), effects)
    }

    @Test
    fun `a copy over a ledger with something in it asks with both sides`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()

        val question: ReplaceQuestion = vm.question()
        assertEquals(listOf(3, 2), listOf(question.preview.copy.movements, question.preview.phone.movements))
        assertEquals(1, question.preview.onlyOnPhone.movements)
        assertEquals(phone, store.ledger)
        assertFalse(vm.state.value.isBringing)
    }

    @Test
    fun `a copy is on its way until its file is read`() = runTest(testDispatcher) {
        fileRead = CompletableDeferred()
        val vm: BringCopyViewModel = recordedViewModel()

        vm.onIntent(BringCopyIntent.FilePicked("copy"))
        advanceUntilIdle()
        assertTrue(vm.state.value.isBringing)

        fileRead.complete(Unit)
        advanceUntilIdle()
        assertFalse(vm.state.value.isBringing)
    }

    @Test
    fun `a copy over an untouched ledger lands with no question`() = runTest(testDispatcher) {
        store.ledger = ledgerOf()
        val vm: BringCopyViewModel = recordedViewModel()

        vm.onIntent(BringCopyIntent.FilePicked("copy"))
        advanceUntilIdle()

        assertEquals(copy, store.ledger)
        assertEquals(BringCopySheet.None, vm.state.value.sheet)
        assertEquals(listOf<BringCopyEffect>(landed), effects)
    }

    @Test
    fun `a copy with something unread asks over an untouched ledger too`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = untouchedPhoneThatAsks()

        assertEquals(1, vm.question().preview.unreadRowsOfCopy)
        assertEquals(ledgerOf(), store.ledger)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `going on with a copy with something unread brings the rest`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = untouchedPhoneThatAsks()

        vm.onIntent(BringCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(copy, store.ledger)
        assertEquals(listOf<BringCopyEffect>(landed), effects)
    }

    @Test
    fun `cancelling a copy with something unread leaves the phone as it was`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = untouchedPhoneThatAsks()

        vm.onIntent(BringCopyIntent.SheetDismissed)
        advanceUntilIdle()

        assertEquals(BringCopySheet.None, vm.state.value.sheet)
        assertEquals(ledgerOf(), store.ledger)
    }

    @Test
    fun `each file that is not read says why`() = runTest(testDispatcher) {
        val reasonByFile: Map<SnapshotFile, RefusedFile> = mapOf(
            SnapshotFile.Damaged to RefusedFile.Damaged,
            SnapshotFile.Empty to RefusedFile.Empty,
            SnapshotFile.NotACopy to RefusedFile.NotACopy,
            SnapshotFile.FromANewerApp to RefusedFile.FromANewerApp,
            SnapshotFile.TooLarge to RefusedFile.TooLarge,
        )

        for ([refused: SnapshotFile, reason: RefusedFile] in reasonByFile) {
            file = refused
            val vm: BringCopyViewModel = buildViewModel()

            vm.onIntent(BringCopyIntent.FilePicked("anything"))
            advanceUntilIdle()

            assertEquals(BringCopySheet.FileRefused(reason), vm.state.value.sheet)
            assertEquals(phone, store.ledger)
        }
    }

    @Test
    fun `a file the phone could not open says so`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = buildViewModel()

        vm.onIntent(BringCopyIntent.FileRefused(RefusedFile.Unreadable))

        assertEquals(BringCopySheet.FileRefused(RefusedFile.Unreadable), vm.state.value.sheet)
    }

    @Test
    fun `another file can be chosen from a refusal`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = recordedViewModel()
        vm.onIntent(BringCopyIntent.FileRefused(RefusedFile.NotACopy))

        vm.onIntent(BringCopyIntent.ChooseFileClicked)
        advanceUntilIdle()

        assertEquals(BringCopySheet.None, vm.state.value.sheet)
        assertEquals(listOf<BringCopyEffect>(BringCopyEffect.PickFile), effects)
    }

    @Test
    fun `a phone that cannot be compared says that nothing changed`() = runTest(testDispatcher) {
        store.readFailure = unreadableDisk
        val vm: BringCopyViewModel = recordedViewModel()

        vm.onIntent(BringCopyIntent.FilePicked("copy"))
        advanceUntilIdle()

        assertEquals(listOf<BringCopyEffect>(BringCopyEffect.Notify(ProfileMessage.ImportFailed)), effects)
        assertEquals(phone, store.ledger)
    }

    @Test
    fun `a file picked while the phone backs up is read once that ends`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = recordedViewModel()
        isBackingUpFlow.value = true
        advanceUntilIdle()

        vm.onIntent(BringCopyIntent.FilePicked("copy"))
        advanceUntilIdle()
        val sheetMeanwhile: BringCopySheet = vm.state.value.sheet
        isBackingUpFlow.value = false
        advanceUntilIdle()

        assertEquals(BringCopySheet.None, sheetMeanwhile)
        assertIs<BringCopySheet.Replace>(vm.state.value.sheet)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `confirming replaces the phone and tells what landed`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()

        vm.onIntent(BringCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(copy, store.ledger)
        assertEquals(BringCopySheet.None, vm.state.value.sheet)
        assertEquals(listOf<BringCopyEffect>(landed), effects)
    }

    @Test
    fun `two taps on confirm replace once`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()

        repeat(2) { vm.onIntent(BringCopyIntent.ReplaceConfirmed) }
        advanceUntilIdle()

        assertEquals(1, store.restoreCount)
        assertEquals(listOf<BringCopyEffect>(landed), effects)
    }

    @Test
    fun `the question is busy from the tap until the copy lands`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()

        vm.onIntent(BringCopyIntent.ReplaceConfirmed)

        assertEquals(ReplaceStep.Replacing, vm.question().step)
    }

    @Test
    fun `a confirm while the phone backs up waits its turn`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        isBackingUpFlow.value = true
        advanceUntilIdle()

        vm.onIntent(BringCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()
        val ledgerMeanwhile: LocalSnapshot = store.ledger
        isBackingUpFlow.value = false
        advanceUntilIdle()

        assertEquals(listOf(phone, copy), listOf(ledgerMeanwhile, store.ledger))
    }

    @Test
    fun `a phone that changed under the question is asked about again`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        val changed: LocalSnapshot = ledgerOf("both", "here", "meanwhile")
        store.ledger = changed

        vm.onIntent(BringCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        val question: ReplaceQuestion = vm.question()
        assertEquals(changed, store.ledger)
        assertEquals(2, question.preview.onlyOnPhone.movements)
        assertEquals(ReplaceFailure.PhoneChanged, question.failure)
        assertEquals(ReplaceStep.Asking, question.step)
    }

    @Test
    fun `the second confirm goes through once the change was shown`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        store.ledger = ledgerOf("both", "here", "meanwhile")
        vm.onIntent(BringCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        vm.onIntent(BringCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(copy, store.ledger)
    }

    @Test
    fun `a restore that fails says so in the question`() = runTest(testDispatcher) {
        store.restoreFailure = unreadableDisk
        val vm: BringCopyViewModel = viewModelThatAsks()

        vm.onIntent(BringCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        val question: ReplaceQuestion = vm.question()
        assertEquals(ReplaceFailure.RestoreFailed, question.failure)
        assertEquals(ReplaceStep.Asking, question.step)
        assertEquals(phone, store.ledger)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a second failure counts as a new one to tell`() = runTest(testDispatcher) {
        store.restoreFailure = unreadableDisk
        val vm: BringCopyViewModel = viewModelThatAsks()

        val counts: List<Int> = List(2) {
            vm.onIntent(BringCopyIntent.ReplaceConfirmed)
            advanceUntilIdle()
            vm.question().failureCount
        }

        assertEquals(listOf(1, 2), counts)
    }

    @Test
    fun `cancelling replaces nothing`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()

        vm.onIntent(BringCopyIntent.SheetDismissed)
        vm.onIntent(BringCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(BringCopySheet.None, vm.state.value.sheet)
        assertEquals(phone, store.ledger)
    }

    @Test
    fun `saving first asks where to put the file`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()

        vm.onIntent(BringCopyIntent.SavePhoneFirstClicked)
        advanceUntilIdle()

        assertEquals(
            listOf<BringCopyEffect>(BringCopyEffect.PhoneFileReady("justchill-backup-2026-12-28.json", "{}")),
            effects,
        )
        assertEquals(ReplaceStep.SavingFirst, vm.question().step)
    }

    @Test
    fun `a file saved first comes back to the question`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()

        vm.saveFirst(FileSaveResult.Saved)

        val question: ReplaceQuestion = vm.question()
        assertTrue(question.hasSavedPhoneFirst)
        assertNull(question.failure)
        assertEquals(ReplaceStep.Asking, question.step)
        assertEquals(phone, store.ledger)
        assertTrue(effects.none { effect -> effect is BringCopyEffect.Notify })
        verify(exactly = 1) { exportHistory.recordExport() }
    }

    @Test
    fun `what changed under the question is in the file saved after it`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        store.ledger = ledgerOf("both", "here", "meanwhile")

        vm.saveFirst(FileSaveResult.Saved)

        val question: ReplaceQuestion = vm.question()
        assertEquals(3, question.preview.phone.movements)
        assertEquals(ReplaceFailure.PhoneChanged, question.failure)
        assertTrue(question.hasSavedPhoneFirst)
    }

    @Test
    fun `an amount edited while the file is saved is not in it`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        vm.onIntent(BringCopyIntent.SavePhoneFirstClicked)
        advanceUntilIdle()
        store.ledger = phoneWithAnotherAmount

        vm.onIntent(BringCopyIntent.PhoneFileFinished(FileSaveResult.Saved))
        advanceUntilIdle()

        val question: ReplaceQuestion = vm.question()
        assertFalse(question.hasSavedPhoneFirst)
        assertEquals(ReplaceFailure.PhoneChanged, question.failure)
    }

    @Test
    fun `an amount edited under the question is asked about again`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        val shown: RestorePreview = vm.question().preview
        store.ledger = phoneWithAnotherAmount

        vm.onIntent(BringCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(phoneWithAnotherAmount, store.ledger)
        assertEquals(shown, vm.question().preview)
        assertEquals(ReplaceFailure.PhoneChanged, vm.question().failure)
    }

    @Test
    fun `an amount edited after the save is asked about again as not saved`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        vm.saveFirst(FileSaveResult.Saved)
        assertTrue(vm.question().hasSavedPhoneFirst)
        store.ledger = phoneWithAnotherAmount

        vm.onIntent(BringCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(phoneWithAnotherAmount, store.ledger)
        assertFalse(vm.question().hasSavedPhoneFirst)
        assertEquals(ReplaceFailure.PhoneChanged, vm.question().failure)
    }

    @Test
    fun `a saved phone that cannot be read after a second save is no longer said to be in the file`() =
        runTest(testDispatcher) {
            for (result: FileSaveResult in FileSaveResult.entries) {
                store.readFailure = null
                val vm: BringCopyViewModel = viewModelThatAsks()
                vm.saveFirst(FileSaveResult.Saved)
                assertTrue(vm.question().hasSavedPhoneFirst, "$result")
                vm.onIntent(BringCopyIntent.SavePhoneFirstClicked)
                advanceUntilIdle()
                store.readFailure = unreadableDisk

                vm.onIntent(BringCopyIntent.PhoneFileFinished(result))
                advanceUntilIdle()

                assertFalse(vm.question().hasSavedPhoneFirst, "$result")
            }
        }

    @Test
    fun `a saved phone that cannot be read by the next answer is no longer said to be in the file`() =
        runTest(testDispatcher) {
            val answers: List<BringCopyIntent> =
                listOf(BringCopyIntent.SavePhoneFirstClicked, BringCopyIntent.ReplaceConfirmed)

            for (answer: BringCopyIntent in answers) {
                store.readFailure = null
                val vm: BringCopyViewModel = viewModelThatAsks()
                vm.saveFirst(FileSaveResult.Saved)
                assertTrue(vm.question().hasSavedPhoneFirst, "$answer")
                store.readFailure = unreadableDisk
                store.restoreFailure = unreadableDisk

                vm.onIntent(answer)
                advanceUntilIdle()

                assertFalse(vm.question().hasSavedPhoneFirst, "$answer")
            }
        }

    @Test
    fun `a second save that does not finish keeps the first one`() = runTest(testDispatcher) {
        val unfinished: List<FileSaveResult> = FileSaveResult.entries - FileSaveResult.Saved

        for (result: FileSaveResult in unfinished) {
            val vm: BringCopyViewModel = viewModelThatAsks()
            vm.saveFirst(FileSaveResult.Saved)

            vm.saveFirst(result)

            assertTrue(vm.question().hasSavedPhoneFirst, "$result")
        }
    }

    @Test
    fun `a second save that is cancelled after an edit does not keep the first one`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        vm.saveFirst(FileSaveResult.Saved)
        assertTrue(vm.question().hasSavedPhoneFirst)
        store.ledger = phoneWithAnotherAmount

        vm.saveFirst(FileSaveResult.Cancelled)

        assertFalse(vm.question().hasSavedPhoneFirst)
    }

    @Test
    fun `an edit to what the copy leaves alone is asked about again too`() = runTest(testDispatcher) {
        val withNoLimits: LocalSnapshot = copy.copy(monthlyLimits = null)
        file = SnapshotFile.Copy(DatedSnapshot(Instant.parse("2026-12-15T21:40:00Z"), withNoLimits, unreadRows = 0))
        val vm: BringCopyViewModel = viewModelThatAsks()
        val withALimit: LocalSnapshot = phone.copy(
            monthlyLimits = listOf(MonthlyLimit(YearMonth(2026, Month.DECEMBER), Money(150_000L))),
        )
        store.ledger = withALimit

        vm.onIntent(BringCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(withALimit, store.ledger)
        assertEquals(ReplaceFailure.PhoneChanged, vm.question().failure)
    }

    @Test
    fun `two taps on bring a copy open one picker`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = recordedViewModel()

        repeat(2) {
            vm.onIntent(BringCopyIntent.ChooseFileClicked)
            advanceUntilIdle()
        }

        assertEquals(listOf<BringCopyEffect>(BringCopyEffect.PickFile), effects)
    }

    @Test
    fun `a picker that closed can be opened again`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = recordedViewModel()
        vm.onIntent(BringCopyIntent.ChooseFileClicked)
        vm.onIntent(BringCopyIntent.PickerClosed)

        vm.onIntent(BringCopyIntent.ChooseFileClicked)
        advanceUntilIdle()

        assertEquals(listOf<BringCopyEffect>(BringCopyEffect.PickFile, BringCopyEffect.PickFile), effects)
    }

    @Test
    fun `a copy asked for while the phone backs up does not hold the next one`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = recordedViewModel()
        isBackingUpFlow.value = true
        advanceUntilIdle()
        vm.onIntent(BringCopyIntent.ChooseFileClicked)
        isBackingUpFlow.value = false
        advanceUntilIdle()

        vm.onIntent(BringCopyIntent.ChooseFileClicked)
        advanceUntilIdle()

        assertEquals(BringCopyEffect.PickFile, effects.last())
    }

    @Test
    fun `a file not saved first replaces nothing`() = runTest(testDispatcher) {
        val failureByResult: Map<FileSaveResult, ReplaceFailure?> = mapOf(
            FileSaveResult.Cancelled to null,
            FileSaveResult.Failed to ReplaceFailure.SaveFailed,
            FileSaveResult.Incomplete to ReplaceFailure.SaveIncomplete,
        )

        for ([result: FileSaveResult, failure: ReplaceFailure?] in failureByResult) {
            val vm: BringCopyViewModel = viewModelThatAsks()

            vm.saveFirst(result)

            val question: ReplaceQuestion = vm.question()
            assertEquals(failure, question.failure)
            assertFalse(question.hasSavedPhoneFirst, "$result")
            assertEquals(ReplaceStep.Asking, question.step)
        }
        assertEquals(phone, store.ledger)
        verify(exactly = 0) { exportHistory.recordExport() }
    }

    @Test
    fun `a ledger that cannot be prepared for saving says so in the question`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        exportedJson = CompletableDeferred<String>().apply { completeExceptionally(unreadableDisk) }

        vm.onIntent(BringCopyIntent.SavePhoneFirstClicked)
        advanceUntilIdle()

        assertEquals(ReplaceFailure.SaveFailed, vm.question().failure)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a file ready while the page is hidden brings the question back`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        exportedJson = CompletableDeferred()
        vm.onIntent(BringCopyIntent.SavePhoneFirstClicked)
        vm.onIntent(BringCopyIntent.ScreenVisibilityChanged(isShown = false))
        exportedJson.complete("{}")
        advanceUntilIdle()
        vm.onIntent(BringCopyIntent.ScreenVisibilityChanged(isShown = true))
        advanceUntilIdle()

        assertEquals(ReplaceFailure.SaveFailed, vm.question().failure)
        assertEquals(ReplaceStep.Asking, vm.question().step)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a phone that cannot be compared after saving keeps its question`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        vm.onIntent(BringCopyIntent.SavePhoneFirstClicked)
        advanceUntilIdle()
        store.readFailure = unreadableDisk

        vm.onIntent(BringCopyIntent.PhoneFileFinished(FileSaveResult.Saved))
        advanceUntilIdle()

        assertEquals(ReplaceStep.Asking, vm.question().step)
        assertEquals(ReplaceFailure.PhoneNotRead, vm.question().failure)
    }

    @Test
    fun `a save that ends after cancelling does not open the question again`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        vm.onIntent(BringCopyIntent.SavePhoneFirstClicked)
        advanceUntilIdle()
        effects.clear()

        vm.onIntent(BringCopyIntent.SheetDismissed)
        vm.onIntent(BringCopyIntent.PhoneFileFinished(FileSaveResult.Saved))
        advanceUntilIdle()

        assertEquals(BringCopySheet.None, vm.state.value.sheet)
        assertEquals(listOf<BringCopyEffect>(BringCopyEffect.Notify(ProfileMessage.ExportDone)), effects)
    }

    @Test
    fun `a tap refused while a file is read does not lose the copy`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = recordedViewModel()
        store.onRead = { vm.onIntent(BringCopyIntent.ChooseFileClicked) }
        vm.onIntent(BringCopyIntent.FilePicked("copy"))
        advanceUntilIdle()
        store.onRead = {}

        vm.onIntent(BringCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(copy, store.ledger)
    }

    @Test
    fun `cancelling while the figures are read again leaves no question behind`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        vm.onIntent(BringCopyIntent.SavePhoneFirstClicked)
        advanceUntilIdle()

        store.onRead = { vm.onIntent(BringCopyIntent.SheetDismissed) }
        vm.onIntent(BringCopyIntent.PhoneFileFinished(FileSaveResult.Saved))
        advanceUntilIdle()

        assertEquals(BringCopySheet.None, vm.state.value.sheet)
    }

    @Test
    fun `no other file is asked for until the phone saved first is written`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        vm.onIntent(BringCopyIntent.SavePhoneFirstClicked)
        advanceUntilIdle()
        vm.onIntent(BringCopyIntent.SheetDismissed)
        effects.clear()

        vm.onIntent(BringCopyIntent.ChooseFileClicked)
        advanceUntilIdle()
        val effectsMeanwhile: List<BringCopyEffect> = effects.toList()
        vm.onIntent(BringCopyIntent.PhoneFileFinished(FileSaveResult.Cancelled))
        vm.onIntent(BringCopyIntent.ChooseFileClicked)
        advanceUntilIdle()

        assertEquals(emptyList(), effectsMeanwhile)
        assertEquals(listOf<BringCopyEffect>(BringCopyEffect.PickFile), effects)
    }

    @Test
    fun `a file that arrives while the phone is being saved waits for it`() = runTest(testDispatcher) {
        val vm: BringCopyViewModel = viewModelThatAsks()
        exportedJson = CompletableDeferred()
        vm.onIntent(BringCopyIntent.SavePhoneFirstClicked)
        advanceUntilIdle()
        vm.onIntent(BringCopyIntent.SheetDismissed)

        vm.onIntent(BringCopyIntent.FilePicked("copy"))
        advanceUntilIdle()
        val sheetMeanwhile: BringCopySheet = vm.state.value.sheet
        exportedJson.complete("{}")
        advanceUntilIdle()

        assertEquals(BringCopySheet.None, sheetMeanwhile)
        assertIs<BringCopySheet.Replace>(vm.state.value.sheet)
    }

    @Test
    fun `leaving while a file is read writes nothing`() = runTest(testDispatcher) {
        store.ledger = ledgerOf()
        fileRead = CompletableDeferred()
        val pages = ViewModelStore()
        val vm: BringCopyViewModel = recordedViewModel()
        pages.put("page", vm)
        vm.onIntent(BringCopyIntent.FilePicked("copy"))
        advanceUntilIdle()

        pages.clear()
        fileRead.complete(Unit)
        advanceUntilIdle()

        assertEquals(ledgerOf(), store.ledger)
        assertEquals(emptyList(), effects)
    }

    private suspend fun BringCopyViewModel.saveFirst(result: FileSaveResult) {
        onIntent(BringCopyIntent.SavePhoneFirstClicked)
        testDispatcher.scheduler.advanceUntilIdle()
        onIntent(BringCopyIntent.PhoneFileFinished(result))
        testDispatcher.scheduler.advanceUntilIdle()
    }

    private fun BringCopyViewModel.question(): ReplaceQuestion =
        assertIs<BringCopySheet.Replace>(state.value.sheet).question

    private fun TestScope.viewModelThatAsks(): BringCopyViewModel {
        val vm: BringCopyViewModel = recordedViewModel()
        vm.onIntent(BringCopyIntent.FilePicked("copy"))
        advanceUntilIdle()
        assertIs<BringCopySheet.Replace>(vm.state.value.sheet)
        return vm
    }

    private fun TestScope.untouchedPhoneThatAsks(): BringCopyViewModel {
        store.ledger = ledgerOf()
        file = SnapshotFile.Copy(DatedSnapshot(Instant.parse("2026-12-15T21:40:00Z"), copy, unreadRows = 1))
        return viewModelThatAsks()
    }

    private fun TestScope.recordedViewModel(): BringCopyViewModel {
        val vm: BringCopyViewModel = buildViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect(effects::add) }
        return vm
    }

    private val todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.DECEMBER, 28)))

    private fun buildViewModel(): BringCopyViewModel {
        val previewRestore = PreviewRestoreUseCase(
            liveLedger = store,
            seeds = LedgerSeeds(listOf(LedgerSeed(accounts = emptySet(), categories = emptySet()))),
            timeZone = TimeZone.UTC,
            comparing = Dispatchers.Unconfined,
        )
        return BringCopyViewModel(
            fileReader = {
                fileRead.await()
                file
            },
            previewRestore = previewRestore,
            restoreSnapshot = RestoreSnapshotUseCase(RemoteWriteMutex(), previewRestore, store) { },
            backupController = backupController,
            phoneFileExport = PhoneFileExport(
                phoneFileWriter = PhoneFileWriter(
                    backupRepository = backupRepository,
                    todayFlow = todayFlow,
                    clock = fixedClock,
                    appVersion = "1.0.0",
                ),
                exportHistory = exportHistory,
                todayFlow = todayFlow,
            ),
            todayFlow = todayFlow,
            backupAvailability = FakeBackupAvailability(isAvailable = false),
        )
    }

    private companion object {
        val landed: BringCopyEffect = BringCopyEffect.CopyLanded(
            LandedCopy(
                copyDay = LocalDate(2026, Month.DECEMBER, 15),
                today = LocalDate(2026, Month.DECEMBER, 28),
                movements = 3,
                debts = 0,
            ),
        )
        val unreadableDisk: DomainException = DomainException.DatabaseReadError(
            IllegalStateException("disk"),
            isDefect = true,
        )
    }
}

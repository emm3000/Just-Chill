package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupHealth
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
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeSnapshotStore
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.profile.cloud.cloudCopyReaderOver
import com.emm.justchill.feature.profile.cloud.copiesFromElsewhereOver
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
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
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

class ProfileViewModelReplaceTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val phone: LocalSnapshot = ledgerOf("both", "here")
    private val phoneWithAnotherAmount: LocalSnapshot =
        phone.copy(transactions = phone.transactions.map { it.copy(amount = Money(990L)) })
    private val copy: LocalSnapshot = ledgerOf("both", "x", "y")
    private val store = FakeSnapshotStore(phone)
    private var file: SnapshotFile =
        SnapshotFile.Copy(DatedSnapshot(Instant.parse("2026-12-15T21:40:00Z"), copy))
    private var exportedJson: CompletableDeferred<String> = CompletableDeferred("{}")

    private val isBackingUpFlow: MutableStateFlow<Boolean> = MutableStateFlow(false)
    private val backupController: BackupController = mockk(relaxed = true) {
        every { isBackingUp } returns isBackingUpFlow
        every { events } returns emptyFlow()
        every { health } returns MutableStateFlow(BackupHealth.None)
    }
    private val backupRepository: BackupRepository = mockk(relaxed = true) {
        every { observeLatestLocalChangeAt() } returns flowOf(null)
        coEvery { exportToJson(any(), any()) } coAnswers { exportedJson.await() }
    }
    private val exportHistory: ExportHistory = mockk(relaxed = true) {
        every { daysSinceLastExport(any()) } returns null
    }
    private val fixedClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }
    private val effects: MutableList<ProfileEffect> = mutableListOf()

    @Test
    fun `asking for a copy opens the picker of the phone at once`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = recordedViewModel()

        vm.onIntent(ProfileIntent.BringCopyClicked)
        advanceUntilIdle()

        assertEquals(listOf<ProfileEffect>(ProfileEffect.PickCopy), effects)
        assertEquals(ProfileDialog.None, vm.state.value.dialog)
    }

    @Test
    fun `a copy is not asked for while an operation runs`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = recordedViewModel()
        isBackingUpFlow.value = true
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.BringCopyClicked)
        advanceUntilIdle()

        assertEquals(listOf<ProfileEffect>(ProfileEffect.Notify(ProfileMessage.OperationInProgress)), effects)
    }

    @Test
    fun `a copy over a ledger with something in it asks with both sides`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()

        val question: ReplaceQuestion = vm.question()
        assertEquals(listOf(3, 2), listOf(question.preview.copy.movements, question.preview.phone.movements))
        assertEquals(1, question.preview.onlyOnPhone.movements)
        assertEquals(phone, store.ledger)
        assertEquals(ProfileOp.None, vm.state.value.op)
    }

    @Test
    fun `a copy over an untouched ledger lands with no question`() = runTest(testDispatcher) {
        store.ledger = ledgerOf()
        val vm: ProfileViewModel = recordedViewModel()

        vm.onIntent(ProfileIntent.CopyPicked("copy"))
        advanceUntilIdle()

        assertEquals(copy, store.ledger)
        assertEquals(ProfileDialog.None, vm.state.value.dialog)
        assertEquals(listOf<ProfileEffect>(ProfileEffect.Notify(landed)), effects)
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
            val vm: ProfileViewModel = buildViewModel()

            vm.onIntent(ProfileIntent.CopyPicked("anything"))
            advanceUntilIdle()

            assertEquals(ProfileDialog.FileRefused(reason), vm.state.value.dialog)
            assertEquals(phone, store.ledger)
        }
    }

    @Test
    fun `a file the phone could not open says so`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = buildViewModel()

        vm.onIntent(ProfileIntent.FileRefused(RefusedFile.Unreadable))

        assertEquals(ProfileDialog.FileRefused(RefusedFile.Unreadable), vm.state.value.dialog)
    }

    @Test
    fun `another file can be chosen from a refusal`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = recordedViewModel()
        vm.onIntent(ProfileIntent.FileRefused(RefusedFile.NotACopy))

        vm.onIntent(ProfileIntent.BringCopyClicked)
        advanceUntilIdle()

        assertEquals(ProfileDialog.None, vm.state.value.dialog)
        assertEquals(listOf<ProfileEffect>(ProfileEffect.PickCopy), effects)
    }

    @Test
    fun `a phone that cannot be compared says that nothing changed`() = runTest(testDispatcher) {
        store.readFailure = unreadableDisk
        val vm: ProfileViewModel = recordedViewModel()

        vm.onIntent(ProfileIntent.CopyPicked("copy"))
        advanceUntilIdle()

        assertEquals(listOf<ProfileEffect>(ProfileEffect.Notify(ProfileMessage.ImportFailed)), effects)
        assertEquals(phone, store.ledger)
    }

    @Test
    fun `a file picked while the phone backs up is read once that ends`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = recordedViewModel()
        isBackingUpFlow.value = true
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.CopyPicked("copy"))
        advanceUntilIdle()
        val dialogMeanwhile: ProfileDialog = vm.state.value.dialog
        isBackingUpFlow.value = false
        advanceUntilIdle()

        assertEquals(ProfileDialog.None, dialogMeanwhile)
        assertIs<ProfileDialog.Replace>(vm.state.value.dialog)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `confirming replaces the phone and tells what landed`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()

        vm.onIntent(ProfileIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(copy, store.ledger)
        assertEquals(ProfileDialog.None, vm.state.value.dialog)
        assertEquals(listOf<ProfileEffect>(ProfileEffect.Notify(landed)), effects)
    }

    @Test
    fun `a copy that landed is still to tell until it is told`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        assertFalse(vm.state.value.hasCopyToTell)
        vm.onIntent(ProfileIntent.ReplaceConfirmed)
        advanceUntilIdle()
        assertTrue(vm.state.value.hasCopyToTell)

        vm.onIntent(ProfileIntent.LandedCopyTold)

        assertFalse(vm.state.value.hasCopyToTell)
    }

    @Test
    fun `two taps on confirm replace once`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()

        repeat(2) { vm.onIntent(ProfileIntent.ReplaceConfirmed) }
        advanceUntilIdle()

        assertEquals(1, store.restoreCount)
        assertEquals(listOf<ProfileEffect>(ProfileEffect.Notify(landed)), effects)
    }

    @Test
    fun `the question is busy from the tap until the copy lands`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()

        vm.onIntent(ProfileIntent.ReplaceConfirmed)

        assertEquals(ReplaceStep.Replacing, vm.question().step)
    }

    @Test
    fun `a confirm while the phone backs up waits its turn`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        isBackingUpFlow.value = true
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.ReplaceConfirmed)
        advanceUntilIdle()
        val ledgerMeanwhile: LocalSnapshot = store.ledger
        isBackingUpFlow.value = false
        advanceUntilIdle()

        assertEquals(listOf(phone, copy), listOf(ledgerMeanwhile, store.ledger))
    }

    @Test
    fun `a phone that changed under the question is asked about again`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        val changed: LocalSnapshot = ledgerOf("both", "here", "meanwhile")
        store.ledger = changed

        vm.onIntent(ProfileIntent.ReplaceConfirmed)
        advanceUntilIdle()

        val question: ReplaceQuestion = vm.question()
        assertEquals(changed, store.ledger)
        assertEquals(2, question.preview.onlyOnPhone.movements)
        assertEquals(ReplaceFailure.PhoneChanged, question.failure)
        assertEquals(ReplaceStep.Asking, question.step)
    }

    @Test
    fun `the second confirm goes through once the change was shown`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        store.ledger = ledgerOf("both", "here", "meanwhile")
        vm.onIntent(ProfileIntent.ReplaceConfirmed)
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(copy, store.ledger)
    }

    @Test
    fun `a restore that fails says so in the question`() = runTest(testDispatcher) {
        store.restoreFailure = unreadableDisk
        val vm: ProfileViewModel = viewModelThatAsks()

        vm.onIntent(ProfileIntent.ReplaceConfirmed)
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
        val vm: ProfileViewModel = viewModelThatAsks()

        val counts: List<Int> = List(2) {
            vm.onIntent(ProfileIntent.ReplaceConfirmed)
            advanceUntilIdle()
            vm.question().failureCount
        }

        assertEquals(listOf(1, 2), counts)
    }

    @Test
    fun `cancelling replaces nothing`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()

        vm.onIntent(ProfileIntent.DialogDismissed)
        vm.onIntent(ProfileIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(ProfileDialog.None, vm.state.value.dialog)
        assertEquals(phone, store.ledger)
    }

    @Test
    fun `saving first asks where to put the file`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()

        vm.onIntent(ProfileIntent.SavePhoneFirstClicked)
        advanceUntilIdle()

        assertEquals(
            listOf<ProfileEffect>(ProfileEffect.ExportReady("justchill-backup-2026-12-28.json", "{}")),
            effects,
        )
        assertEquals(ReplaceStep.SavingFirst, vm.question().step)
    }

    @Test
    fun `a file saved first comes back to the question`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()

        vm.saveFirst(FileSaveResult.Saved)

        val question: ReplaceQuestion = vm.question()
        assertTrue(question.hasSavedPhoneFirst)
        assertNull(question.failure)
        assertEquals(ReplaceStep.Asking, question.step)
        assertEquals(phone, store.ledger)
        assertTrue(effects.none { effect -> effect is ProfileEffect.Notify })
        verify(exactly = 1) { exportHistory.recordExport() }
    }

    @Test
    fun `what changed under the question is in the file saved after it`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        store.ledger = ledgerOf("both", "here", "meanwhile")

        vm.saveFirst(FileSaveResult.Saved)

        val question: ReplaceQuestion = vm.question()
        assertEquals(3, question.preview.phone.movements)
        assertEquals(ReplaceFailure.PhoneChanged, question.failure)
        assertTrue(question.hasSavedPhoneFirst)
    }

    @Test
    fun `an amount edited while the file is saved is not in it`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        vm.onIntent(ProfileIntent.SavePhoneFirstClicked)
        advanceUntilIdle()
        store.ledger = phoneWithAnotherAmount

        vm.onIntent(ProfileIntent.ExportFinished(FileSaveResult.Saved))
        advanceUntilIdle()

        val question: ReplaceQuestion = vm.question()
        assertFalse(question.hasSavedPhoneFirst)
        assertEquals(ReplaceFailure.PhoneChanged, question.failure)
    }

    @Test
    fun `an amount edited under the question is asked about again`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        val shown: RestorePreview = vm.question().preview
        store.ledger = phoneWithAnotherAmount

        vm.onIntent(ProfileIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(phoneWithAnotherAmount, store.ledger)
        assertEquals(shown, vm.question().preview)
        assertEquals(ReplaceFailure.PhoneChanged, vm.question().failure)
    }

    @Test
    fun `an amount edited after the save is asked about again as not saved`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        vm.saveFirst(FileSaveResult.Saved)
        assertTrue(vm.question().hasSavedPhoneFirst)
        store.ledger = phoneWithAnotherAmount

        vm.onIntent(ProfileIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(phoneWithAnotherAmount, store.ledger)
        assertFalse(vm.question().hasSavedPhoneFirst)
        assertEquals(ReplaceFailure.PhoneChanged, vm.question().failure)
    }

    @Test
    fun `coming back after an edit no longer says that the phone is in the file`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        vm.saveFirst(FileSaveResult.Saved)
        assertTrue(vm.question().hasSavedPhoneFirst)

        vm.leaveAndComeBack { store.ledger = phoneWithAnotherAmount }

        assertFalse(vm.question().hasSavedPhoneFirst)
        assertEquals(ReplaceFailure.PhoneChanged, vm.question().failure)
    }

    @Test
    fun `coming back to an unchanged phone leaves the question as it was`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        vm.saveFirst(FileSaveResult.Saved)
        val before: ReplaceQuestion = vm.question()

        vm.leaveAndComeBack { store.ledger = phone.copy(transactions = phone.transactions.map { it.copy() }) }
        val question: ReplaceQuestion = vm.question()
        vm.onIntent(ProfileIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(before, question)
        assertEquals(copy, store.ledger)
    }

    @Test
    fun `a phone that cannot be read on coming back says so`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()

        vm.leaveAndComeBack { store.readFailure = unreadableDisk }

        assertEquals(ReplaceFailure.PhoneNotRead, vm.question().failure)
    }

    @Test
    fun `a saved phone that cannot be read on coming back is no longer said to be in the file`() =
        runTest(testDispatcher) {
            val vm: ProfileViewModel = viewModelThatAsks()
            vm.saveFirst(FileSaveResult.Saved)
            assertTrue(vm.question().hasSavedPhoneFirst)

            vm.leaveAndComeBack { store.readFailure = unreadableDisk }

            assertFalse(vm.question().hasSavedPhoneFirst)
        }

    @Test
    fun `a saved phone that cannot be read after a second save is no longer said to be in the file`() =
        runTest(testDispatcher) {
            for (result: FileSaveResult in FileSaveResult.entries) {
                store.readFailure = null
                val vm: ProfileViewModel = viewModelThatAsks()
                vm.saveFirst(FileSaveResult.Saved)
                assertTrue(vm.question().hasSavedPhoneFirst, "$result")
                vm.onIntent(ProfileIntent.SavePhoneFirstClicked)
                advanceUntilIdle()
                store.readFailure = unreadableDisk

                vm.onIntent(ProfileIntent.ExportFinished(result))
                advanceUntilIdle()

                assertFalse(vm.question().hasSavedPhoneFirst, "$result")
            }
        }

    @Test
    fun `a saved phone that cannot be read by the next answer is no longer said to be in the file`() =
        runTest(testDispatcher) {
            val answers: List<ProfileIntent> =
                listOf(ProfileIntent.SavePhoneFirstClicked, ProfileIntent.ReplaceConfirmed)

            for (answer: ProfileIntent in answers) {
                store.readFailure = null
                val vm: ProfileViewModel = viewModelThatAsks()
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
            val vm: ProfileViewModel = viewModelThatAsks()
            vm.saveFirst(FileSaveResult.Saved)

            vm.saveFirst(result)

            assertTrue(vm.question().hasSavedPhoneFirst, "$result")
        }
    }

    @Test
    fun `a second save that is cancelled after an edit does not keep the first one`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        vm.saveFirst(FileSaveResult.Saved)
        assertTrue(vm.question().hasSavedPhoneFirst)
        store.ledger = phoneWithAnotherAmount

        vm.saveFirst(FileSaveResult.Cancelled)

        assertFalse(vm.question().hasSavedPhoneFirst)
    }

    @Test
    fun `an edit to what the copy leaves alone is asked about again too`() = runTest(testDispatcher) {
        file = SnapshotFile.Copy(DatedSnapshot(Instant.parse("2026-12-15T21:40:00Z"), copy.copy(monthlyLimits = null)))
        val vm: ProfileViewModel = viewModelThatAsks()
        val withALimit: LocalSnapshot = phone.copy(
            monthlyLimits = listOf(MonthlyLimit(YearMonth(2026, Month.DECEMBER), Money(150_000L))),
        )
        store.ledger = withALimit

        vm.onIntent(ProfileIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(withALimit, store.ledger)
        assertEquals(ReplaceFailure.PhoneChanged, vm.question().failure)
    }

    @Test
    fun `a confirm given before the edit is shown does not replace it`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()

        vm.leaveAndComeBack {
            store.ledger = phoneWithAnotherAmount
            store.onRead = {
                store.onRead = {}
                vm.onIntent(ProfileIntent.ReplaceConfirmed)
            }
        }

        assertEquals(phoneWithAnotherAmount, store.ledger)
        assertEquals(ReplaceFailure.PhoneChanged, vm.question().failure)
        assertEquals(1, vm.question().failureCount)
    }

    @Test
    fun `two taps on bring a copy open one picker`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = recordedViewModel()

        repeat(2) {
            vm.onIntent(ProfileIntent.BringCopyClicked)
            advanceUntilIdle()
        }

        assertEquals(listOf<ProfileEffect>(ProfileEffect.PickCopy), effects)
    }

    @Test
    fun `a picker that closed can be opened again`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = recordedViewModel()
        vm.onIntent(ProfileIntent.BringCopyClicked)
        vm.onIntent(ProfileIntent.PickerClosed)

        vm.onIntent(ProfileIntent.BringCopyClicked)
        advanceUntilIdle()

        assertEquals(listOf<ProfileEffect>(ProfileEffect.PickCopy, ProfileEffect.PickCopy), effects)
    }

    @Test
    fun `a copy asked for while the phone backs up does not hold the next one`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = recordedViewModel()
        isBackingUpFlow.value = true
        advanceUntilIdle()
        vm.onIntent(ProfileIntent.BringCopyClicked)
        isBackingUpFlow.value = false
        advanceUntilIdle()

        vm.onIntent(ProfileIntent.BringCopyClicked)
        advanceUntilIdle()

        assertEquals(ProfileEffect.PickCopy, effects.last())
    }

    @Test
    fun `two taps on save a copy open one picker`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = recordedViewModel()

        repeat(2) {
            vm.onIntent(ProfileIntent.ExportRequested)
            advanceUntilIdle()
        }

        assertEquals(listOf<ProfileEffect>(phoneFile), effects)
    }

    @Test
    fun `any end of a save lets another one start`() = runTest(testDispatcher) {
        for (result: FileSaveResult in FileSaveResult.entries) {
            effects.clear()
            val vm: ProfileViewModel = recordedViewModel()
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
        val vm: ProfileViewModel = recordedViewModel()
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false))
        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))

        vm.onIntent(ProfileIntent.ExportRequested)
        advanceUntilIdle()

        assertEquals(phoneFile, effects.last())
    }

    @Test
    fun `a file not saved first replaces nothing`() = runTest(testDispatcher) {
        val failureByResult: Map<FileSaveResult, ReplaceFailure?> = mapOf(
            FileSaveResult.Cancelled to null,
            FileSaveResult.Failed to ReplaceFailure.SaveFailed,
            FileSaveResult.Incomplete to ReplaceFailure.SaveIncomplete,
        )

        for ([result: FileSaveResult, failure: ReplaceFailure?] in failureByResult) {
            val vm: ProfileViewModel = viewModelThatAsks()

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
        val vm: ProfileViewModel = viewModelThatAsks()
        exportedJson = CompletableDeferred<String>().apply { completeExceptionally(unreadableDisk) }

        vm.onIntent(ProfileIntent.SavePhoneFirstClicked)
        advanceUntilIdle()

        assertEquals(ReplaceFailure.SaveFailed, vm.question().failure)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a file ready while the page is hidden brings the question back`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        exportedJson = CompletableDeferred()
        vm.onIntent(ProfileIntent.SavePhoneFirstClicked)
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false))
        exportedJson.complete("{}")
        advanceUntilIdle()
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))
        advanceUntilIdle()

        assertEquals(ReplaceFailure.SaveFailed, vm.question().failure)
        assertEquals(ReplaceStep.Asking, vm.question().step)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a phone that cannot be compared after saving keeps its question`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        vm.onIntent(ProfileIntent.SavePhoneFirstClicked)
        advanceUntilIdle()
        store.readFailure = unreadableDisk

        vm.onIntent(ProfileIntent.ExportFinished(FileSaveResult.Saved))
        advanceUntilIdle()

        assertEquals(ReplaceStep.Asking, vm.question().step)
        assertEquals(ReplaceFailure.PhoneNotRead, vm.question().failure)
    }

    @Test
    fun `a save that ends after cancelling does not open the question again`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        vm.onIntent(ProfileIntent.SavePhoneFirstClicked)
        advanceUntilIdle()
        effects.clear()

        vm.onIntent(ProfileIntent.DialogDismissed)
        vm.onIntent(ProfileIntent.ExportFinished(FileSaveResult.Saved))
        advanceUntilIdle()

        assertEquals(ProfileDialog.None, vm.state.value.dialog)
        assertEquals(listOf<ProfileEffect>(ProfileEffect.Notify(ProfileMessage.ExportDone)), effects)
    }

    @Test
    fun `a dialog refused while a file is read does not lose the copy`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = recordedViewModel()
        store.onRead = { vm.onIntent(ProfileIntent.ThemeClicked) }
        vm.onIntent(ProfileIntent.CopyPicked("copy"))
        advanceUntilIdle()
        store.onRead = {}

        vm.onIntent(ProfileIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(copy, store.ledger)
    }

    @Test
    fun `cancelling while the figures are read again leaves no question behind`() = runTest(testDispatcher) {
        val vm: ProfileViewModel = viewModelThatAsks()
        vm.onIntent(ProfileIntent.SavePhoneFirstClicked)
        advanceUntilIdle()

        store.onRead = { vm.onIntent(ProfileIntent.DialogDismissed) }
        vm.onIntent(ProfileIntent.ExportFinished(FileSaveResult.Saved))
        advanceUntilIdle()

        assertEquals(ProfileDialog.None, vm.state.value.dialog)
    }

    private suspend fun ProfileViewModel.saveFirst(result: FileSaveResult) {
        onIntent(ProfileIntent.SavePhoneFirstClicked)
        testDispatcher.scheduler.advanceUntilIdle()
        onIntent(ProfileIntent.ExportFinished(result))
        testDispatcher.scheduler.advanceUntilIdle()
    }

    private fun ProfileViewModel.leaveAndComeBack(meanwhile: () -> Unit) {
        onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false))
        meanwhile()
        onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))
        testDispatcher.scheduler.advanceUntilIdle()
    }

    private fun ProfileViewModel.question(): ReplaceQuestion =
        assertIs<ProfileDialog.Replace>(state.value.dialog).question

    private fun TestScope.viewModelThatAsks(): ProfileViewModel {
        val vm: ProfileViewModel = recordedViewModel()
        vm.onIntent(ProfileIntent.CopyPicked("copy"))
        advanceUntilIdle()
        assertIs<ProfileDialog.Replace>(vm.state.value.dialog)
        return vm
    }

    private fun TestScope.recordedViewModel(): ProfileViewModel {
        val vm: ProfileViewModel = buildViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect(effects::add) }
        return vm
    }

    private val todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.DECEMBER, 28)))

    private fun buildViewModel(): ProfileViewModel {
        val previewRestore = PreviewRestoreUseCase(
            liveLedger = store,
            seeds = LedgerSeeds(listOf(LedgerSeed(accounts = emptySet(), categories = emptySet()))),
            timeZone = TimeZone.UTC,
            comparing = Dispatchers.Unconfined,
        )
        return ProfileViewModel(
            fileReader = { file },
            previewRestore = previewRestore,
            restoreSnapshot = RestoreSnapshotUseCase(RemoteWriteMutex(), previewRestore, store) { },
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
                    clock = fixedClock,
                    appVersion = "1.0.0",
                ),
                exportHistory = exportHistory,
                todayFlow = todayFlow,
            ),
            rows = ProfileRowsReader(
                todayFlow = todayFlow,
                monthlyLimitRepository = FakeMonthlyLimits(),
                categoryRepository = mockk { every { all() } returns flowOf(emptyList()) },
                accountRepository = ReadOnlyAccountRepository(),
                getSessionStatus = mockk { every { this@mockk.invoke() } returns emptyFlow() },
            ),
            todayFlow = todayFlow,
        )
    }

    private companion object {
        val phoneFile: ProfileEffect = ProfileEffect.ExportReady("justchill-backup-2026-12-28.json", "{}")
        val landed: ProfileMessage = ProfileMessage.ImportDone(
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

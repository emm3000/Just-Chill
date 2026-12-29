package com.emm.justchill.feature.profile.choose

import androidx.lifecycle.ViewModelStore
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.RestoreCloudSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.FakeSnapshotStore
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.cloudSnapshotTakenAt
import com.emm.justchill.feature.profile.cloud.FakeBackupController
import com.emm.justchill.feature.profile.cloud.FakeBackupRepository
import com.emm.justchill.feature.profile.cloud.dec27
import com.emm.justchill.feature.profile.cloud.decemberAt
import com.emm.justchill.feature.profile.cloud.healthOf
import com.emm.justchill.feature.profile.cloud.momentOn
import com.emm.justchill.feature.profile.identity.FakeAuthRepository
import com.emm.justchill.feature.profile.identity.SessionUiState
import com.emm.justchill.feature.profile.identity.ana
import com.emm.justchill.feature.profile.replace.LandedCopy
import com.emm.justchill.feature.profile.replace.ReplaceFailure
import com.emm.justchill.feature.profile.replace.ReplaceQuestion
import com.emm.justchill.feature.profile.replace.ReplaceStep
import com.emm.justchill.feature.profile.replace.ledgerOf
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
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class ChooseCopyViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val phone: LocalSnapshot = ledgerOf("both", "here")
    private val copy: LocalSnapshot = ledgerOf("both", "x", "y")
    private val newest: CloudSnapshot = cloudSnapshotTakenAt(decemberAt(day = 26))
    private val older: CloudSnapshot = cloudSnapshotTakenAt(decemberAt(day = 24))

    private val auth = FakeAuthRepository()
    private val controller = FakeBackupController()
    private val keptThisPhoneAndUploaded: List<String> =
        listOf("keep this phone, copies seen until ${newest.takenAt}", "consent and copy")
    private val snapshots = FakeCloudSnapshots(listOf(newest, older)).also { it.content = copy }
    private val store = FakeSnapshotStore(phone)
    private val exportHistory = FakeExportHistory()
    private val recordedMarks: MutableMap<String, BackupMark> = mutableMapOf()
    private val effects: MutableList<ChooseCopyEffect> = mutableListOf()

    @Test
    fun `the copies of the account are listed`() = runTest(testDispatcher) {
        snapshots.listing = CompletableDeferred()
        val vm: ChooseCopyViewModel = shownPage()
        assertEquals(AccountCopies.Loading, vm.state.value.copies)

        snapshots.listing.complete(Unit)
        advanceUntilIdle()

        assertEquals(AccountCopies.Listed(listOf(newest, older)), vm.state.value.copies)
        assertEquals(SessionUiState.SignedIn("ana@example.com"), vm.state.value.session)
    }

    @Test
    fun `without a session the page asks to sign in`() = runTest(testDispatcher) {
        auth.sessionStatus.value = SessionStatus.NotAuthenticated

        val vm: ChooseCopyViewModel = shownPage()

        assertEquals(AccountCopies.NeedsSession, vm.state.value.copies)
    }

    @Test
    fun `signing in brings the list`() = runTest(testDispatcher) {
        auth.sessionStatus.value = SessionStatus.NotAuthenticated
        val vm: ChooseCopyViewModel = shownPage()

        auth.sessionStatus.value = ana
        advanceUntilIdle()

        assertEquals(AccountCopies.Listed(listOf(newest, older)), vm.state.value.copies)
    }

    @Test
    fun `a session that expired asks to sign in`() = runTest(testDispatcher) {
        snapshots.listFailure = expired

        val vm: ChooseCopyViewModel = shownPage()

        assertEquals(AccountCopies.NeedsSession, vm.state.value.copies)
    }

    @Test
    fun `signing in again as the same person reads the list again`() = runTest(testDispatcher) {
        snapshots.listFailure = expired
        val vm: ChooseCopyViewModel = shownPage()
        snapshots.listFailure = null

        vm.onIntent(ChooseCopyIntent.PageShown)
        advanceUntilIdle()

        assertEquals(AccountCopies.Listed(listOf(newest, older)), vm.state.value.copies)
    }

    @Test
    fun `an account with no copies says so`() = runTest(testDispatcher) {
        snapshots.copies = emptyList()

        val vm: ChooseCopyViewModel = shownPage()

        assertEquals(AccountCopies.None, vm.state.value.copies)
        assertEquals(ChooseCopySheet.None, vm.state.value.sheet)
    }

    @Test
    fun `a list that was not read says why`() = runTest(testDispatcher) {
        val reasonByFailure: Map<DomainException, CopyRefusal> = mapOf(
            offline to CopyRefusal.NoConnection,
            DomainException.RemoteRejected("no", statusCode = 500, cause = IllegalStateException("no")) to
                CopyRefusal.CloudRefused,
            DomainException.Unknown(IllegalStateException("no")) to CopyRefusal.Unexplained,
        )

        for ((failure: DomainException, reason: CopyRefusal) in reasonByFailure) {
            snapshots.listFailure = failure
            val vm: ChooseCopyViewModel = shownPage()

            assertEquals(AccountCopies.NotRead(reason), vm.state.value.copies)
        }
    }

    @Test
    fun `trying again reads the list again`() = runTest(testDispatcher) {
        snapshots.listFailure = offline
        val vm: ChooseCopyViewModel = shownPage()
        snapshots.listFailure = null

        vm.onIntent(ChooseCopyIntent.ReadAgainClicked)
        advanceUntilIdle()

        assertEquals(AccountCopies.Listed(listOf(newest, older)), vm.state.value.copies)
    }

    @Test
    fun `a chosen copy asks with both sides before it replaces anything`() = runTest(testDispatcher) {
        val vm: ChooseCopyViewModel = pageThatAsks()

        val question: ReplaceQuestion = vm.question()
        assertEquals(listOf(3, 2), listOf(question.preview.copy.movements, question.preview.phone.movements))
        assertEquals(decemberAt(day = 24), question.preview.copyTakenAt)
        assertEquals(phone, store.ledger)
        assertNull(vm.state.value.copyOnItsWay)
    }

    @Test
    fun `a copy on its way holds the other taps`() = runTest(testDispatcher) {
        snapshots.download = CompletableDeferred()
        val vm: ChooseCopyViewModel = shownPage()

        vm.onIntent(ChooseCopyIntent.CopyChosen(older))
        vm.onIntent(ChooseCopyIntent.CopyChosen(older))
        vm.onIntent(ChooseCopyIntent.CopyChosen(newest))
        advanceUntilIdle()

        assertEquals(older, vm.state.value.copyOnItsWay)
        assertEquals(listOf(older), snapshots.verified)
    }

    @Test
    fun `confirming brings the copy and leaves its mark`() = runTest(testDispatcher) {
        val vm: ChooseCopyViewModel = pageThatAsks()

        vm.onIntent(ChooseCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(copy, store.ledger)
        assertEquals(listOf<ChooseCopyEffect>(landed), effects)
        assertEquals(older.takenAt.toEpochMilliseconds(), recordedMarks["ana"]?.snapshotTakenAt)
        assertEquals(emptyList(), controller.asked)
    }

    @Test
    fun `two taps on confirm replace once`() = runTest(testDispatcher) {
        val vm: ChooseCopyViewModel = pageThatAsks()

        repeat(2) { vm.onIntent(ChooseCopyIntent.ReplaceConfirmed) }
        advanceUntilIdle()

        assertEquals(1, store.restoreCount)
        assertEquals(listOf<ChooseCopyEffect>(landed), effects)
    }

    @Test
    fun `an untouched phone takes the copy with no question`() = runTest(testDispatcher) {
        store.ledger = ledgerOf()
        val vm: ChooseCopyViewModel = shownPage()

        vm.onIntent(ChooseCopyIntent.CopyChosen(older))
        advanceUntilIdle()

        assertEquals(copy, store.ledger)
        assertEquals(listOf<ChooseCopyEffect>(landed), effects)
    }

    @Test
    fun `a phone that changed under the question is asked about again`() = runTest(testDispatcher) {
        val vm: ChooseCopyViewModel = pageThatAsks()
        val changed: LocalSnapshot = ledgerOf("both", "here", "meanwhile")
        store.ledger = changed

        vm.onIntent(ChooseCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(changed, store.ledger)
        assertEquals(ReplaceFailure.PhoneChanged, vm.question().failure)
        assertEquals(ReplaceStep.Asking, vm.question().step)
        assertEquals(emptyMap(), recordedMarks)
    }

    @Test
    fun `coming back to a phone that changed asks about it again`() = runTest(testDispatcher) {
        val vm: ChooseCopyViewModel = pageThatAsks()
        store.ledger = ledgerOf("both", "here", "meanwhile")

        vm.onIntent(ChooseCopyIntent.PageShown)
        advanceUntilIdle()

        assertEquals(3, vm.question().preview.phone.movements)
        assertEquals(ReplaceFailure.PhoneChanged, vm.question().failure)
    }

    @Test
    fun `a replacement that fails says so in the question`() = runTest(testDispatcher) {
        store.restoreFailure = unreadableDisk
        val vm: ChooseCopyViewModel = pageThatAsks()

        vm.onIntent(ChooseCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(ReplaceFailure.RestoreFailed, vm.question().failure)
        assertEquals(phone, store.ledger)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `cancelling replaces nothing`() = runTest(testDispatcher) {
        val vm: ChooseCopyViewModel = pageThatAsks()

        vm.onIntent(ChooseCopyIntent.SheetDismissed)
        vm.onIntent(ChooseCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(ChooseCopySheet.None, vm.state.value.sheet)
        assertEquals(phone, store.ledger)
    }

    @Test
    fun `a phone saved first comes back to the question`() = runTest(testDispatcher) {
        val vm: ChooseCopyViewModel = pageThatAsks()

        vm.onIntent(ChooseCopyIntent.SavePhoneFirstClicked)
        advanceUntilIdle()
        val stepMeanwhile: ReplaceStep = vm.question().step
        vm.onIntent(ChooseCopyIntent.ExportFinished(FileSaveResult.Saved))
        advanceUntilIdle()

        assertEquals(ReplaceStep.SavingFirst, stepMeanwhile)
        assertEquals(
            listOf<ChooseCopyEffect>(ChooseCopyEffect.PhoneFileReady("justchill-backup-2026-12-27.json", "{}")),
            effects,
        )
        assertTrue(vm.question().hasSavedPhoneFirst)
        assertEquals(ReplaceStep.Asking, vm.question().step)
        assertEquals(1, exportHistory.exports)
        assertEquals(phone, store.ledger)
    }

    @Test
    fun `a phone file that did not finish is no export`() = runTest(testDispatcher) {
        val vm: ChooseCopyViewModel = pageThatAsks()
        vm.onIntent(ChooseCopyIntent.SavePhoneFirstClicked)
        advanceUntilIdle()

        vm.onIntent(ChooseCopyIntent.ExportFinished(FileSaveResult.Failed))
        advanceUntilIdle()

        assertEquals(ReplaceFailure.SaveFailed, vm.question().failure)
        assertEquals(0, exportHistory.exports)
    }

    @Test
    fun `a copy that did not come says why`() = runTest(testDispatcher) {
        val reasonByFailure: Map<DomainException, CopyRefusal> = mapOf(
            damaged to CopyRefusal.Damaged,
            DomainException.ValidationError("newer", ValidationCode.BackupVersionUnsupported) to
                CopyRefusal.FromANewerApp,
            offline to CopyRefusal.NoConnection,
            DomainException.RemoteRejected("no", statusCode = 404, cause = IllegalStateException("no")) to
                CopyRefusal.CloudRefused,
            unreadableDisk to CopyRefusal.Unexplained,
        )

        for ((failure: DomainException, reason: CopyRefusal) in reasonByFailure) {
            snapshots.verifyFailure = failure
            val vm: ChooseCopyViewModel = shownPage()

            vm.onIntent(ChooseCopyIntent.CopyChosen(newest))
            advanceUntilIdle()

            assertEquals(reason, vm.refused().reason)
            assertNull(vm.state.value.copyOnItsWay)
            assertEquals(phone, store.ledger)
        }
    }

    @Test
    fun `a damaged copy points at the one before it`() = runTest(testDispatcher) {
        snapshots.verifyFailure = damaged
        val vm: ChooseCopyViewModel = shownPage()

        vm.onIntent(ChooseCopyIntent.CopyChosen(newest))
        advanceUntilIdle()

        assertEquals(momentOn(day = 24), vm.refused().before)
    }

    @Test
    fun `the oldest copy has none before it`() = runTest(testDispatcher) {
        snapshots.verifyFailure = damaged
        val vm: ChooseCopyViewModel = shownPage()

        vm.onIntent(ChooseCopyIntent.CopyChosen(older))
        advanceUntilIdle()

        assertNull(vm.refused().before)
        assertTrue(vm.refused().hasOthers)
    }

    @Test
    fun `a session that ends while a copy comes asks to sign in`() = runTest(testDispatcher) {
        snapshots.verifyFailure = expired
        val vm: ChooseCopyViewModel = shownPage()

        vm.onIntent(ChooseCopyIntent.CopyChosen(newest))
        advanceUntilIdle()

        assertEquals(AccountCopies.NeedsSession, vm.state.value.copies)
        assertEquals(ChooseCopySheet.None, vm.state.value.sheet)
    }

    @Test
    fun `another account drops the copy of the one before`() = runTest(testDispatcher) {
        val vm: ChooseCopyViewModel = pageThatAsks()
        val ofBeto: CloudSnapshot = cloudSnapshotTakenAt(decemberAt(day = 20), userId = "beto")
        snapshots.copies = listOf(ofBeto)

        auth.sessionStatus.value = SessionStatus.Authenticated(AuthUser(userId = "beto", email = "beto@example.com"))
        advanceUntilIdle()
        vm.onIntent(ChooseCopyIntent.ReplaceConfirmed)
        advanceUntilIdle()

        assertEquals(ChooseCopySheet.None, vm.state.value.sheet)
        assertEquals(AccountCopies.Listed(listOf(ofBeto)), vm.state.value.copies)
        assertEquals(phone, store.ledger)
    }

    @Test
    fun `a session that ends while an untouched phone is written still tells what landed`() = runTest(testDispatcher) {
        store.ledger = ledgerOf()
        store.writing = CompletableDeferred()
        val vm: ChooseCopyViewModel = shownPage()
        vm.onIntent(ChooseCopyIntent.CopyChosen(older))
        advanceUntilIdle()

        auth.sessionStatus.value = SessionStatus.NotAuthenticated
        advanceUntilIdle()
        store.writing.complete(Unit)
        advanceUntilIdle()

        assertEquals(copy, store.ledger)
        assertEquals(listOf<ChooseCopyEffect>(landed), effects)
    }

    @Test
    fun `a session that ends while a copy comes brings nothing`() = runTest(testDispatcher) {
        store.ledger = ledgerOf()
        snapshots.download = CompletableDeferred()
        val vm: ChooseCopyViewModel = shownPage()
        vm.onIntent(ChooseCopyIntent.CopyChosen(older))
        advanceUntilIdle()

        auth.sessionStatus.value = SessionStatus.NotAuthenticated
        advanceUntilIdle()
        snapshots.download.complete(Unit)
        advanceUntilIdle()

        assertEquals(ledgerOf(), store.ledger)
        assertEquals(AccountCopies.NeedsSession, vm.state.value.copies)
    }

    @Test
    fun `leaving while a copy comes writes nothing`() = runTest(testDispatcher) {
        store.ledger = ledgerOf()
        snapshots.download = CompletableDeferred()
        val pages = ViewModelStore()
        val vm: ChooseCopyViewModel = shownPage()
        pages.put("page", vm)
        vm.onIntent(ChooseCopyIntent.CopyChosen(newest))
        advanceUntilIdle()

        pages.clear()
        snapshots.download.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(newest), snapshots.verified)
        assertEquals(ledgerOf(), store.ledger)
        assertEquals(emptyMap(), recordedMarks)
    }

    @Test
    fun `keeping the phone goes on to the consent`() = runTest(testDispatcher) {
        val vm: ChooseCopyViewModel = shownPage(isAfterSignIn = true)

        vm.onIntent(ChooseCopyIntent.KeepPhoneClicked)
        advanceUntilIdle()

        assertEquals(ChooseCopySheet.CloudConsent, vm.state.value.sheet)
        assertEquals(emptyList(), controller.asked)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `the first upload starts with the consent`() = runTest(testDispatcher) {
        val vm: ChooseCopyViewModel = shownPage(isAfterSignIn = true)
        vm.onIntent(ChooseCopyIntent.KeepPhoneClicked)

        repeat(2) { vm.onIntent(ChooseCopyIntent.ConsentGiven) }
        advanceUntilIdle()

        assertEquals(keptThisPhoneAndUploaded, controller.asked)
        assertEquals(listOf<ChooseCopyEffect>(ChooseCopyEffect.Leave), effects)
    }

    @Test
    fun `postponing the consent leaves with nothing uploaded`() = runTest(testDispatcher) {
        val vm: ChooseCopyViewModel = shownPage(isAfterSignIn = true)
        vm.onIntent(ChooseCopyIntent.KeepPhoneClicked)

        vm.onIntent(ChooseCopyIntent.ConsentPostponed)
        advanceUntilIdle()

        assertEquals(emptyList(), controller.asked)
        assertEquals(listOf<ChooseCopyEffect>(ChooseCopyEffect.Leave), effects)
    }

    @Test
    fun `with the consent already given keeping the phone is the decision`() = runTest(testDispatcher) {
        controller.health.value = healthOf(mark = null)
        val vm: ChooseCopyViewModel = shownPage(isAfterSignIn = true)

        vm.onIntent(ChooseCopyIntent.KeepPhoneClicked)
        advanceUntilIdle()

        assertEquals(ChooseCopySheet.None, vm.state.value.sheet)
        assertEquals(keptThisPhoneAndUploaded, controller.asked)
        assertEquals(listOf<ChooseCopyEffect>(ChooseCopyEffect.Leave), effects)
    }

    @Test
    fun `after signing in an account found empty goes on to the consent`() = runTest(testDispatcher) {
        snapshots.copies = emptyList()

        val vm: ChooseCopyViewModel = shownPage(isAfterSignIn = true)

        assertEquals(ChooseCopySheet.CloudConsent, vm.state.value.sheet)
        vm.onIntent(ChooseCopyIntent.ConsentGiven)
        assertEquals(listOf("consent and copy"), controller.asked)
    }

    private fun TestScope.pageThatAsks(): ChooseCopyViewModel {
        val vm: ChooseCopyViewModel = shownPage()
        vm.onIntent(ChooseCopyIntent.CopyChosen(older))
        advanceUntilIdle()
        assertEquals(ReplaceStep.Asking, vm.question().step)
        return vm
    }

    private fun TestScope.shownPage(isAfterSignIn: Boolean = false): ChooseCopyViewModel {
        val vm: ChooseCopyViewModel = buildViewModel(ChooseCopyRoute(isAfterSignIn))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect(effects::add) }
        advanceUntilIdle()
        return vm
    }

    private fun ChooseCopyViewModel.question(): ReplaceQuestion =
        assertIs<ChooseCopySheet.Replace>(state.value.sheet).question

    private fun ChooseCopyViewModel.refused(): RefusedCopy =
        assertIs<ChooseCopySheet.Refused>(state.value.sheet).refused

    private fun buildViewModel(route: ChooseCopyRoute): ChooseCopyViewModel {
        val previewRestore = PreviewRestoreUseCase(
            liveLedger = store,
            seeds = LedgerSeeds(listOf(LedgerSeed(accounts = emptySet(), categories = emptySet()))),
            timeZone = TimeZone.UTC,
            comparing = Dispatchers.Unconfined,
        )
        return ChooseCopyViewModel(
            route = route,
            getSessionStatus = GetSessionStatusUseCase(auth),
            cloudSnapshots = snapshots,
            previewRestore = previewRestore,
            restoreCloudSnapshot = RestoreCloudSnapshotUseCase(
                remoteWriteMutex = RemoteWriteMutex(),
                authRepository = auth,
                previewRestore = previewRestore,
                snapshotStore = store,
                backupMarkRecorder = { userId: String, mark: BackupMark -> recordedMarks[userId] = mark },
            ),
            backupController = controller,
            backupRepository = FakeBackupRepository(),
            exportHistory = exportHistory,
            todayFlow = FakeTodayFlow(MutableStateFlow(dec27)),
            clock = object : Clock {
                override fun now(): Instant = Instant.parse("2026-12-27T15:00:00Z")
            },
            appVersion = "2.7.0",
        )
    }

    private companion object {
        val offline: DomainException = DomainException.NetworkUnavailable(IllegalStateException("offline"))
        val expired: DomainException = DomainException.Unauthorized("expired")
        val damaged: DomainException = DomainException.ValidationError("damaged", ValidationCode.BackupFileInvalid)
        val unreadableDisk: DomainException = DomainException.DatabaseReadError(
            IllegalStateException("disk"),
            isDefect = true,
        )
        val landed: ChooseCopyEffect = ChooseCopyEffect.CopyLanded(
            LandedCopy(
                copyDay = LocalDate(2026, Month.DECEMBER, 24),
                today = LocalDate(2026, Month.DECEMBER, 27),
                movements = 3,
                debts = 0,
            ),
        )
    }
}

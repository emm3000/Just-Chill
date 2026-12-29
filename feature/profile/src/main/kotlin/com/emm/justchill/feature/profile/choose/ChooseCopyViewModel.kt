package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.domain.shared.backup.cloud.RestoreCloudSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.VerifiedCloudSnapshot
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.feature.profile.identity.SessionUiState
import com.emm.justchill.feature.profile.identity.toSessionUiState
import com.emm.justchill.feature.profile.replace.CopyReplacement
import com.emm.justchill.feature.profile.replace.LandedCopy
import com.emm.justchill.feature.profile.replace.PhoneFile
import com.emm.justchill.feature.profile.replace.PhoneFileWriter
import com.emm.justchill.feature.profile.replace.ReplaceFailure
import com.emm.justchill.feature.profile.replace.ReplaceQuestion
import com.emm.justchill.feature.profile.replace.ReplaceStep
import com.emm.justchill.feature.profile.replace.toReplaceFailure
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

class ChooseCopyViewModel(
    route: ChooseCopyRoute,
    getSessionStatus: GetSessionStatusUseCase,
    private val cloudSnapshots: CloudSnapshots,
    previewRestore: PreviewRestoreUseCase,
    private val restoreCloudSnapshot: RestoreCloudSnapshotUseCase,
    private val backupController: BackupController,
    backupRepository: BackupRepository,
    private val exportHistory: ExportHistory,
    todayFlow: TodayFlow,
    clock: Clock,
    appVersion: String,
) : MviViewModel<ChooseCopyUiState, ChooseCopyIntent, ChooseCopyEffect>(
    ChooseCopyUiState(isAfterSignIn = route.isAfterSignIn, today = todayFlow.today()),
) {
    private val phoneFileWriter = PhoneFileWriter(backupRepository, todayFlow, clock, appVersion)

    private val copyReplacement = CopyReplacement(
        previewRestore = previewRestore,
        today = todayFlow::today,
        show = { question: ReplaceQuestion ->
            updateState { copy(copyOnItsWay = null, sheet = ChooseCopySheet.Replace(question)) }
        },
        land = { landed: LandedCopy ->
            updateState { copy(sheet = ChooseCopySheet.None) }
            leaveWith(ChooseCopyEffect.CopyLanded(landed))
        },
    )

    private val questionTurn: Mutex = Mutex()
    private var reading: Job? = null
    private var bringing: Job? = null
    private var hasLeft: Boolean = false

    init {
        todayFlow()
            .onEach { today: LocalDate -> updateState { copy(today = today) } }
            .launchSafeIn(onError = { null })

        getSessionStatus()
            .distinctUntilChangedBy { status: SessionStatus -> status.userIdOrNull() ?: status }
            .onEach(::startOverWith)
            .launchSafeIn(onError = { null })
    }

    override fun onIntent(intent: ChooseCopyIntent) {
        if (hasLeft) return
        when (intent) {
            ChooseCopyIntent.PageShown -> onPageShown()

            ChooseCopyIntent.ReadAgainClicked -> readCopies()

            is ChooseCopyIntent.CopyChosen -> if (currentState.canChoose) bring(intent.copy)

            ChooseCopyIntent.SheetDismissed -> closeSheet()

            is ChooseCopyIntent.ExportFinished -> onExportFinished(intent.result)

            is ChooseCopyIntent.AnswerToTheQuestion -> onAnswer(intent)

            ChooseCopyIntent.KeepPhoneClicked -> if (currentState.canChoose) keepThePhone()

            ChooseCopyIntent.ConsentGiven -> if (currentState.sheet == ChooseCopySheet.CloudConsent) {
                keepThePhone(hasConsent = true)
            }

            ChooseCopyIntent.ConsentPostponed -> leaveWith(ChooseCopyEffect.Leave)
        }
    }

    private fun startOverWith(status: SessionStatus) {
        reading?.cancel()
        bringing?.cancel()
        copyReplacement.letGo()
        val session: SessionUiState = status.toSessionUiState()
        updateState {
            copy(
                session = session,
                copies = if (session == SessionUiState.SignedOut) AccountCopies.NeedsSession else AccountCopies.Loading,
                copyOnItsWay = null,
                sheet = ChooseCopySheet.None,
            )
        }
        if (session is SessionUiState.SignedIn) readCopies()
    }

    private fun readCopies() {
        reading?.cancel()
        updateState { copy(copies = AccountCopies.Loading) }
        reading = launchSafe(
            onError = { error: DomainException ->
                updateState { copy(copies = error.toUnreadCopies()) }
                null
            },
        ) {
            val newestFirst: List<CloudSnapshot> = cloudSnapshots.newestFirst()
            val copies: AccountCopies =
                if (newestFirst.isEmpty()) AccountCopies.None else AccountCopies.Listed(newestFirst)
            updateState { copy(copies = copies) }
            if (copies == AccountCopies.None && currentState.isAfterSignIn) keepThePhone()
        }
    }

    private fun onPageShown() {
        if (currentState.copies == AccountCopies.NeedsSession && currentState.session is SessionUiState.SignedIn) {
            readCopies()
        }
        val question: ReplaceQuestion = currentState.questionAt(ReplaceStep.Asking) ?: return
        val isUnanswered: () -> Boolean = { currentState.questionAt(ReplaceStep.Asking) == question }
        launchAboutTheQuestion(
            onFailure = {
                if (isUnanswered()) updateState { askingAgainWithPhoneNotCompared(ReplaceFailure.PhoneNotRead) }
            },
        ) {
            copyReplacement.askAgainIfPhoneChanged(question, isUnanswered)
        }
    }

    private fun bring(chosen: CloudSnapshot) {
        updateState { copy(copyOnItsWay = chosen) }
        bringing = launchSafe(
            onError = { error: DomainException ->
                updateState { failingToBring(chosen, error) }
                null
            },
        ) {
            val verified: VerifiedCloudSnapshot = cloudSnapshots.verify(chosen)
            copyReplacement.bring(verified.datedSnapshot) { shown: PreviewedLedger ->
                restoreCloudSnapshot(verified, shown)
            }
        }
    }

    private fun closeSheet() {
        if (currentState.questionAt(ReplaceStep.Replacing) != null) return
        copyReplacement.letGo()
        updateState { copy(sheet = ChooseCopySheet.None) }
    }

    private fun onAnswer(intent: ChooseCopyIntent.AnswerToTheQuestion) {
        val question: ReplaceQuestion = currentState.questionAt(ReplaceStep.Asking) ?: return
        updateState { copy(sheet = ChooseCopySheet.Replace(question.leavingFor(intent.step))) }
        launchAboutTheQuestion(onFailure = { updateState { askingAgainWithPhoneNotCompared(intent.failure) } }) {
            when (intent) {
                ChooseCopyIntent.SavePhoneFirstClicked -> {
                    copyReplacement.holdPhoneBeingSaved()
                    val file: PhoneFile = phoneFileWriter.write()
                    sendEffect(ChooseCopyEffect.PhoneFileReady(file.name, file.json))
                }

                ChooseCopyIntent.ReplaceConfirmed -> copyReplacement.confirm(question)
            }
        }
    }

    private fun onExportFinished(result: FileSaveResult) {
        if (result == FileSaveResult.Saved) exportHistory.recordExport()
        val question: ReplaceQuestion = currentState.questionAt(ReplaceStep.SavingFirst) ?: return
        launchAboutTheQuestion(
            onFailure = {
                val failure: ReplaceFailure = result.toReplaceFailure() ?: ReplaceFailure.PhoneNotRead
                updateState { askingAgainWithPhoneNotCompared(failure) }
            },
        ) {
            copyReplacement.askAfterSaving(question, result)
        }
    }

    private fun keepThePhone(hasConsent: Boolean = backupController.health.value.canUploadToDestination) {
        if (hasConsent) {
            val copies: AccountCopies = currentState.copies
            if (copies is AccountCopies.Listed) backupController.keepThisPhone(copies.newestFirst.first().takenAt)
            backupController.acknowledgeDestination(requestCycle = true)
            leaveWith(ChooseCopyEffect.Leave)
        } else {
            updateState { copy(sheet = ChooseCopySheet.CloudConsent) }
        }
    }

    private fun leaveWith(effect: ChooseCopyEffect) {
        if (hasLeft) return
        hasLeft = true
        updateState { copy(sheet = ChooseCopySheet.None) }
        sendEffect(effect)
    }

    private fun launchAboutTheQuestion(onFailure: () -> Unit, block: suspend () -> Unit) {
        launchSafe(
            onError = {
                onFailure()
                null
            },
        ) {
            questionTurn.withLock { block() }
        }
    }
}

private fun DomainException.toUnreadCopies(): AccountCopies = when (this) {
    is DomainException.Unauthorized -> AccountCopies.NeedsSession

    is DomainException.NotFound,
    is DomainException.UndoRefused,
    is DomainException.ValidationError,
    is DomainException.DatabaseError,
    is DomainException.DatabaseReadError,
    is DomainException.Busy,
    is DomainException.NetworkUnavailable,
    is DomainException.RemoteRejected,
    is DomainException.BackupsNotErased,
    is DomainException.IdentityNotDeleted,
    is DomainException.Unknown,
    is DomainException.SerializationError,
    -> AccountCopies.NotRead(toCopyRefusal())
}

private fun SessionStatus.userIdOrNull(): String? = (this as? SessionStatus.Authenticated)?.user?.userId

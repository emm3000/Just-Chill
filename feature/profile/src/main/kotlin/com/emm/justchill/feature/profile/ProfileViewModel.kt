package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import com.emm.justchill.core.domain.shared.backup.SnapshotFileReader
import com.emm.justchill.core.domain.shared.backup.cloud.CheckCopiesFromElsewhereUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger
import com.emm.justchill.core.domain.shared.backup.toBackupFailureReason
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.ExportTransactionsCsvUseCase
import com.emm.justchill.core.domain.transaction.TransactionsCsv
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.feature.profile.cloud.BeforeTheFirstUpload
import com.emm.justchill.feature.profile.cloud.CloudCopyReader
import com.emm.justchill.feature.profile.cloud.CloudCopyStatus
import com.emm.justchill.feature.profile.identity.toSessionUiState
import com.emm.justchill.feature.profile.replace.CopyReplacement
import com.emm.justchill.feature.profile.replace.LandedCopy
import com.emm.justchill.feature.profile.replace.PhoneFile
import com.emm.justchill.feature.profile.replace.PhoneFileWriter
import com.emm.justchill.feature.profile.replace.ReplaceFailure
import com.emm.justchill.feature.profile.replace.ReplaceQuestion
import com.emm.justchill.feature.profile.replace.ReplaceStep
import com.emm.justchill.feature.profile.replace.toReplaceFailure
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    backupRepository: BackupRepository,
    private val fileReader: SnapshotFileReader,
    previewRestore: PreviewRestoreUseCase,
    private val restoreSnapshot: RestoreSnapshotUseCase,
    private val backupController: BackupController,
    private val cloudCopyReader: CloudCopyReader,
    hasCopiesFromElsewhere: CheckCopiesFromElsewhereUseCase,
    private val localExportHistory: ExportHistory,
    private val todayFlow: TodayFlow,
    monthlyLimitRepository: MonthlyLimitRepository,
    categoryRepository: CategoryRepository,
    accountRepository: AccountRepository,
    getSessionStatus: GetSessionStatusUseCase,
    backupAvailability: BackupAvailability,
    private val exportTransactionsCsv: ExportTransactionsCsvUseCase,
    appVersion: String,
    clock: Clock,
    private val themeSetting: ThemeSetting,
) : MviViewModel<ProfileUiState, ProfileIntent, ProfileEffect>(
    ProfileUiState(
        lastExport = localExportHistory.toLastExportUi(todayFlow.today()),
        isCloudBackupAvailable = backupAvailability.isAvailable,
        theme = themeSetting.choice.value,
    ),
) {
    private val outbox = ProfileEffectOutbox(send = ::sendEffect)

    private val phoneFileWriter = PhoneFileWriter(backupRepository, todayFlow, clock, appVersion)

    private val copyReplacement = CopyReplacement(
        previewRestore = previewRestore,
        today = todayFlow::today,
        show = { question: ReplaceQuestion -> updateState { withDialog(ProfileDialog.Replace(question)) } },
        land = { landed: LandedCopy ->
            updateState { withDialog(ProfileDialog.None).copy(hasCopyToTell = true) }
            outbox.post(ProfileEffect.Notify(ProfileMessage.ImportDone(landed)))
        },
    )

    private val onDomainError: (DomainException) -> ProfileEffect = ProfileEffect::ShowError

    private val limitRead = RestartableRead {
        todayFlow()
            .map(YearMonth::of)
            .distinctUntilChanged()
            .flatMapLatest(monthlyLimitRepository::inForceIn)
            .onEach { amount: Money? -> updateState { copy(monthlyLimit = MonthlyLimitUi.Answered(amount)) } }
            .launchSafeIn(
                onError = {
                    updateState { copy(monthlyLimit = monthlyLimit.afterFailure()) }
                    null
                },
            )
    }

    private val categoriesRead = RestartableRead {
        categoryRepository.all()
            .onEach { categories: List<Category> ->
                updateState { copy(categoryCount = categories.size, hasCategoryReadFailed = false) }
            }
            .launchSafeIn(
                onError = { error: DomainException ->
                    updateState { copy(hasCategoryReadFailed = true) }
                    outbox.post(ProfileEffect.ShowReadError(error))
                    null
                },
            )
    }

    private val accountsRead = RestartableRead {
        accountRepository.all()
            .onEach { accounts: List<Account> ->
                updateState { copy(accountNames = accounts.map(Account::name), hasAccountReadFailed = false) }
            }
            .launchSafeIn(
                onError = {
                    updateState { copy(hasAccountReadFailed = true) }
                    null
                },
            )
    }

    private val cloudCopyRead = RestartableRead {
        cloudCopyReader()
            .onEach { status: CloudCopyStatus -> updateState { withCloudCopy(status) } }
            .launchSafeIn(
                onError = {
                    updateState { withCloudCopy(CloudCopyStatus.Unreadable) }
                    null
                },
            )
    }

    private val beforeTheFirstUpload = BeforeTheFirstUpload(
        status = state.map { it.cloudCopy },
        hasCopiesFromElsewhere = hasCopiesFromElsewhere,
        launch = { onFailure: () -> Unit, block: suspend () -> Unit ->
            launchSafe(
                onError = {
                    onFailure()
                    null
                },
                block = block,
            )
        },
        setLooking = { isLooking: Boolean -> updateState { copy(isLookingForCopies = isLooking) } },
        offerCopies = { outbox.post(ProfileEffect.OfferCopies) },
        askConsentIfMissing = { updateState { askingConsentOverThePage() } },
    )

    init {
        todayFlow()
            .onEach { today -> updateState { copy(lastExport = localExportHistory.toLastExportUi(today)) } }
            .launchSafeIn(onError = onDomainError)

        themeSetting.choice
            .onEach { choice: ThemeChoice -> updateState { copy(theme = choice) } }
            .launchSafeIn(onError = onDomainError)

        getSessionStatus()
            .onEach { status: SessionStatus -> updateState { copy(session = status.toSessionUiState()) } }
            .launchSafeIn(onError = onDomainError)

        backupController.isBackingUp
            .onEach { backingUp -> updateState { withBackupProgress(backingUp) } }
            .launchSafeIn(onError = onDomainError)

        backupController.events
            .onEach { event -> outbox.post(ProfileEffect.Notify(event.toProfileMessage())) }
            .launchSafeIn(onError = onDomainError)
    }

    override fun onIntent(intent: ProfileIntent) {
        when (intent) {
            is ProfileIntent.ScreenVisibilityChanged -> {
                outbox.onVisibilityChanged(intent.isShown)
                if (intent.isShown) {
                    limitRead.restartIfStopped()
                    categoriesRead.restartIfStopped()
                    accountsRead.restartIfStopped()
                    cloudCopyRead.restartIfStopped()
                    currentState.questionAt(ReplaceStep.Asking)?.let(::askAgainIfPhoneChanged)
                } else {
                    beforeTheFirstUpload.stopWaiting()
                }
            }

            ProfileIntent.ExportRequested -> if (!currentState.isChoosingFile) {
                launchOp(ProfileOp.Exporting, onDomainError) { prepareExport() }
            }

            is ProfileIntent.CsvExport -> onCsvExportIntent(intent)

            is ProfileIntent.ExportFinished -> exportFinished(intent.result)

            is ProfileIntent.Replacement -> onReplacementIntent(intent)

            is ProfileIntent.DialogChange -> changeDialog(intent.dialog)

            is ProfileIntent.ActionOfADialog -> closeDialogAndRun(intent)

            ProfileIntent.BackUpNow ->
                outbox.unlessBusy(currentState.op) { backupController.requestBackup(manual = true) }

            is ProfileIntent.CloudCopyRead -> cloudCopyReader.answer(intent, cloudCopyRead)

            ProfileIntent.BackFromSignIn -> beforeTheFirstUpload.decideOnceSignedIn()

            ProfileIntent.ConsentReviewed ->
                outbox.unlessBusy(currentState.op, beforeTheFirstUpload::decideNow)
        }
    }

    private fun closeDialogAndRun(action: ProfileIntent.ActionOfADialog) {
        updateState { copy(dialog = ProfileDialog.None) }
        when (action) {
            is ProfileIntent.ThemeChosen -> themeSetting.choose(action.choice)

            ProfileIntent.ConsentGiven ->
                backupController.acknowledgeDestination(requestCycle = currentState.op == ProfileOp.None)
        }
    }

    private fun changeDialog(dialog: ProfileDialog) {
        val isRefused: Boolean = dialog != ProfileDialog.None && currentState.op != ProfileOp.None
        copyReplacement.letGo()
        updateStateThenTellCsvFailureWithNoSheet { withDialog(if (isRefused) ProfileDialog.None else dialog) }
        if (isRefused) outbox.post(ProfileEffect.Notify(ProfileMessage.OperationInProgress))
    }

    private fun launchOp(
        op: ProfileOp,
        onError: (DomainException) -> ProfileEffect?,
        canWaitItsTurn: Boolean = false,
        block: suspend () -> Unit,
    ) {
        if (currentState.op != ProfileOp.None && !canWaitItsTurn) {
            outbox.post(ProfileEffect.Notify(ProfileMessage.OperationInProgress))
            return
        }
        val startsNow: Boolean = currentState.op == ProfileOp.None
        if (startsNow) updateState { copy(op = op) }
        launchSafe(onError = onError) {
            if (!startsNow) {
                while (currentState.op != ProfileOp.None) state.first { it.op == ProfileOp.None }
                updateState { copy(op = op) }
            }
            try {
                block()
            } finally {
                updateState { copy(op = ProfileOp.None) }
            }
        }
    }

    private suspend fun prepareExport() {
        val file: PhoneFile = phoneFileWriter.write()
        if (!outbox.isShown && currentState.questionAt(ReplaceStep.SavingFirst) != null) {
            updateState { askingAgain(ReplaceFailure.SaveFailed) }
        } else {
            updateState { copy(isChoosingFile = outbox.isShown) }
            outbox.post(ProfileEffect.ExportReady(fileName = file.name, json = file.json))
        }
    }

    private fun exportFinished(result: FileSaveResult) {
        updateState { copy(isChoosingFile = false) }
        if (result == FileSaveResult.Saved) {
            localExportHistory.recordExport()
            updateState { copy(lastExport = localExportHistory.toLastExportUi(todayFlow.today())) }
        }
        val question: ReplaceQuestion? = currentState.questionAt(ReplaceStep.SavingFirst)
        if (question == null) {
            result.toProfileMessage()?.let { message -> outbox.post(ProfileEffect.Notify(message)) }
            return
        }
        launchOp(
            op = ProfileOp.Importing,
            onError = {
                val failure: ReplaceFailure = result.toReplaceFailure() ?: ReplaceFailure.PhoneNotRead
                updateState { askingAgainWithPhoneNotCompared(failure) }
                null
            },
            canWaitItsTurn = true,
        ) {
            copyReplacement.askAfterSaving(question, result)
        }
    }

    private fun onCsvExportIntent(intent: ProfileIntent.CsvExport) {
        when (intent) {
            ProfileIntent.CsvExportRequested -> launchOp(
                op = ProfileOp.Exporting,
                onError = {
                    updateStateThenTellCsvFailureWithNoSheet { withCsvFailure() }
                    null
                },
            ) {
                updateState { copy(csvFailure = null) }
                val csv: TransactionsCsv = exportTransactionsCsv()
                updateStateThenTellCsvFailureWithNoSheet { withDialog(ProfileDialog.None) }
                outbox.post(ProfileEffect.CsvReady(csv.fileName, csv.content))
            }

            ProfileIntent.CsvShareFailed -> updateStateThenTellCsvFailureWithNoSheet { withCsvFailure() }

            ProfileIntent.CsvFailureShown -> updateState { copy(csvFailure = csvFailure?.copy(isShown = true)) }
        }
    }

    private fun updateStateThenTellCsvFailureWithNoSheet(change: ProfileUiState.() -> ProfileUiState) {
        updateState(change)
        if (!currentState.hasCsvFailureWithNoSheet) return
        updateState { copy(csvFailure = null) }
        outbox.post(ProfileEffect.Notify(ProfileMessage.CsvExportFailed))
    }

    private fun onReplacementIntent(intent: ProfileIntent.Replacement) {
        when (intent) {
            ProfileIntent.BringCopyClicked -> if (!currentState.isChoosingFile) {
                changeDialog(ProfileDialog.None)
                val isBusy: Boolean = currentState.op != ProfileOp.None
                updateState { copy(isChoosingFile = !isBusy && outbox.isShown) }
                outbox.post(
                    if (isBusy) ProfileEffect.Notify(ProfileMessage.OperationInProgress) else ProfileEffect.PickCopy,
                )
            }

            ProfileIntent.PickerClosed -> updateState { copy(isChoosingFile = false) }

            is ProfileIntent.CopyPicked -> launchOp(
                op = ProfileOp.Importing,
                onError = { ProfileEffect.Notify(ProfileMessage.ImportFailed) },
                canWaitItsTurn = true,
            ) {
                val file: SnapshotFile = fileReader.read(intent.text)
                file.refusal()?.let { reason: RefusedFile ->
                    updateState { withDialog(ProfileDialog.FileRefused(reason)) }
                }
                if (file is SnapshotFile.Copy) {
                    copyReplacement.bring(file.snapshot) { shown: PreviewedLedger ->
                        restoreSnapshot(file.snapshot, shown)
                    }
                }
            }

            ProfileIntent.LandedCopyTold -> updateState { copy(hasCopyToTell = false) }

            is ProfileIntent.FileRefused -> updateState { withDialog(ProfileDialog.FileRefused(intent.reason)) }

            is ProfileIntent.AnswerToTheQuestion -> onAnswer(intent)
        }
    }

    private fun askAgainIfPhoneChanged(question: ReplaceQuestion) {
        val isUnanswered: () -> Boolean = { currentState.questionAt(ReplaceStep.Asking) == question }
        launchOp(
            op = ProfileOp.Importing,
            onError = {
                if (isUnanswered()) updateState { askingAgainWithPhoneNotCompared(ReplaceFailure.PhoneNotRead) }
                null
            },
            canWaitItsTurn = true,
        ) {
            copyReplacement.askAgainIfPhoneChanged(question, isUnanswered)
        }
    }

    private fun onAnswer(intent: ProfileIntent.AnswerToTheQuestion) {
        val question: ReplaceQuestion = currentState.questionAt(ReplaceStep.Asking) ?: return
        updateState { withDialog(ProfileDialog.Replace(question.leavingFor(intent.step))) }
        launchOp(
            op = intent.op,
            onError = {
                updateState { askingAgainWithPhoneNotCompared(intent.failure) }
                null
            },
            canWaitItsTurn = true,
        ) {
            when (intent) {
                ProfileIntent.SavePhoneFirstClicked -> {
                    copyReplacement.holdPhoneBeingSaved()
                    prepareExport()
                }

                ProfileIntent.ReplaceConfirmed -> copyReplacement.confirm(question)
            }
        }
    }
}

private fun ProfileEffectOutbox.unlessBusy(op: ProfileOp, run: () -> Unit) {
    if (op == ProfileOp.None) run() else post(ProfileEffect.Notify(ProfileMessage.OperationInProgress))
}

private fun ProfileUiState.withBackupProgress(backingUp: Boolean): ProfileUiState = when {
    backingUp && op == ProfileOp.None -> copy(op = ProfileOp.BackingUp)
    !backingUp && op == ProfileOp.BackingUp -> copy(op = ProfileOp.None)
    else -> this
}

private fun ExportHistory.toLastExportUi(today: LocalDate): LastExportUi =
    daysSinceLastExport(today)?.let(LastExportUi::DaysAgo) ?: LastExportUi.Never

private fun BackupEvent.toProfileMessage(): ProfileMessage = when (this) {
    BackupEvent.Succeeded -> ProfileMessage.BackupDone
    is BackupEvent.Failed -> ProfileMessage.BackupFailed(cause.toBackupFailureReason())
}

private fun CloudCopyReader.answer(intent: ProfileIntent.CloudCopyRead, read: RestartableRead) {
    when (intent) {
        ProfileIntent.PageResumed -> onPageShown()

        ProfileIntent.PagePaused -> onPageHidden()

        ProfileIntent.CloudCopyReadAgain -> {
            readAgain()
            read.restartIfStopped()
        }
    }
}

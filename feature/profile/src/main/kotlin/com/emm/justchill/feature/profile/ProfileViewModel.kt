package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.SnapshotFileReader
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.toBackupFailureReason
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.ExportTransactionsCsvUseCase
import com.emm.justchill.core.domain.transaction.TransactionsCsv
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.feature.profile.cloud.CloudCopyReader
import com.emm.justchill.feature.profile.cloud.CloudCopyStatus
import com.emm.justchill.feature.profile.cloud.isConsentMissingOnceSignedIn
import com.emm.justchill.feature.profile.identity.toSessionUiState
import kotlin.time.Clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

class ProfileViewModel(
    private val backupRepository: BackupRepository,
    fileReader: SnapshotFileReader,
    previewRestore: PreviewRestoreUseCase,
    restoreSnapshot: RestoreSnapshotUseCase,
    private val backupController: BackupController,
    private val cloudCopyReader: CloudCopyReader,
    private val localExportHistory: ExportHistory,
    private val todayFlow: TodayFlow,
    categoryRepository: CategoryRepository,
    accountRepository: AccountRepository,
    getSessionStatus: GetSessionStatusUseCase,
    backupAvailability: BackupAvailability,
    private val exportTransactionsCsv: ExportTransactionsCsvUseCase,
    private val appVersion: String,
    private val clock: Clock,
    private val themeSetting: ThemeSetting,
) : MviViewModel<ProfileUiState, ProfileIntent, ProfileEffect>(
    ProfileUiState(
        lastExport = localExportHistory.toLastExportUi(todayFlow.today()),
        isCloudBackupAvailable = backupAvailability.isAvailable,
        theme = themeSetting.choice.value,
    ),
) {
    private val outbox = ProfileEffectOutbox(send = ::sendEffect)

    private val copyReplacement = CopyReplacement(
        fileReader = fileReader,
        previewRestore = previewRestore,
        restoreSnapshot = restoreSnapshot,
        today = todayFlow::today,
        show = { dialog: ProfileDialog -> updateState { withDialog(dialog) } },
        tell = { message: ProfileMessage -> outbox.post(ProfileEffect.Notify(message)) },
    )

    private val onDomainError: (DomainException) -> ProfileEffect = ProfileEffect::ShowError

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

    private var consentAfterSignIn: Job? = null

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
                    categoriesRead.restartIfStopped()
                    accountsRead.restartIfStopped()
                    cloudCopyRead.restartIfStopped()
                    currentState.questionAt(ReplaceStep.Asking)?.let(::askAgainIfPhoneChanged)
                } else {
                    consentAfterSignIn?.cancel()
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

            ProfileIntent.BackUpNow -> if (currentState.op == ProfileOp.None) {
                backupController.requestBackup(manual = true)
            } else {
                outbox.post(ProfileEffect.Notify(ProfileMessage.OperationInProgress))
            }

            ProfileIntent.CloudCopyReadAgain -> {
                cloudCopyReader.readAgain()
                cloudCopyRead.restartIfStopped()
            }

            ProfileIntent.BackFromSignIn -> askConsentOnceSignedIn()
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

    private fun askConsentOnceSignedIn() {
        consentAfterSignIn?.cancel()
        consentAfterSignIn = launchSafe(onError = onDomainError) {
            if (state.map { it.cloudCopy }.isConsentMissingOnceSignedIn()) updateState { askingConsentOverThePage() }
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
        val json: String = backupRepository.exportToJson(
            exportedAt = clock.now().toEpochMilliseconds(),
            appVersion = appVersion,
        )
        if (!outbox.isShown && currentState.questionAt(ReplaceStep.SavingFirst) != null) {
            updateState { askingAgain(ReplaceFailure.SaveFailed) }
        } else {
            updateState { copy(isChoosingFile = outbox.isShown) }
            outbox.post(ProfileEffect.ExportReady(fileName = backupFileName(todayFlow.today()), json = json))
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
                copyReplacement.open(intent.text)
            }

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

private fun backupFileName(today: LocalDate): String = "justchill-backup-$today.json"

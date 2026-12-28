package com.emm.justchill.feature.profile

import androidx.lifecycle.viewModelScope
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.auth.DeleteUserAccountUseCase
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.auth.SignOutUseCase
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupStaleness
import com.emm.justchill.core.domain.shared.backup.BackupVerification
import com.emm.justchill.core.domain.shared.backup.BackupVerifier
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.GetBackupStalenessUseCase
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.SnapshotFileReader
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.toBackupFailureReason
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.ExportTransactionsCsvUseCase
import com.emm.justchill.core.domain.transaction.TransactionsCsv
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.core.presentation.theme.ThemeChoice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

class ProfileViewModel(
    private val backupRepository: BackupRepository,
    fileReader: SnapshotFileReader,
    previewRestore: PreviewRestoreUseCase,
    restoreSnapshot: RestoreSnapshotUseCase,
    private val signOut: SignOutUseCase,
    private val deleteUserAccount: DeleteUserAccountUseCase,
    private val backupController: BackupController,
    private val backupVerifier: BackupVerifier,
    private val getBackupStaleness: GetBackupStalenessUseCase,
    private val logger: DiagnosticsLogger,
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

    private val todayDates: StateFlow<LocalDate> = todayFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, todayFlow.today())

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

    init {
        todayDates
            .onEach { today -> updateState { copy(lastExport = localExportHistory.toLastExportUi(today)) } }
            .launchSafeIn(onError = onDomainError)

        themeSetting.choice
            .onEach { choice: ThemeChoice -> updateState { copy(theme = choice) } }
            .launchSafeIn(onError = onDomainError)

        getSessionStatus()
            .onEach { status ->
                val sessionUiState: SessionUiState = when (status) {
                    is SessionStatus.Authenticated -> SessionUiState.SignedIn(status.user.email)
                    SessionStatus.NotAuthenticated -> SessionUiState.SignedOut
                    SessionStatus.Initializing -> SessionUiState.Initializing
                }
                updateState { withSession(sessionUiState) }
            }
            .launchSafeIn(onError = onDomainError)

        backupController.isBackingUp
            .onEach { backingUp -> updateState { withBackupProgress(backingUp) } }
            .launchSafeIn(onError = onDomainError)

        backupController.events
            .onEach { event -> outbox.post(ProfileEffect.Notify(event.toProfileMessage())) }
            .launchSafeIn(onError = onDomainError)

        combine(
            state.map { it.session }.distinctUntilChanged(),
            backupController.health,
            backupController.isBackingUp,
            backupRepository.observeLatestLocalChangeAt().unobservedOnFailure(logger),
            todayDates,
        ) { sessionUiState, health, backingUp, _, _ ->
            resolveBackupRow(sessionUiState, health, backingUp, getBackupStaleness, logger)
        }
            .onEach { row -> updateState { copy(backupRow = row) } }
            .launchSafeIn(onError = onDomainError)
    }

    override fun onIntent(intent: ProfileIntent) {
        when (intent) {
            is ProfileIntent.ScreenVisibilityChanged -> {
                outbox.onVisibilityChanged(intent.isShown)
                if (intent.isShown) {
                    categoriesRead.restartIfStopped()
                    accountsRead.restartIfStopped()
                    currentState.questionAt(ReplaceStep.Asking)?.let(::askAgainIfPhoneChanged)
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
        }
    }

    private fun closeDialogAndRun(action: ProfileIntent.ActionOfADialog) {
        updateState { copy(dialog = ProfileDialog.None) }
        when (action) {
            ProfileIntent.BackUpNow -> when (val refusal: ProfileMessage? = currentState.backUpRefusal()) {
                null -> backupController.requestBackup(manual = true)
                else -> outbox.post(ProfileEffect.Notify(refusal))
            }

            ProfileIntent.VerifyBackup -> when (val refusal: ProfileMessage? = currentState.verifyRefusal()) {
                null -> launchOp(
                    op = ProfileOp.VerifyingBackup,
                    onError = { ProfileEffect.Notify(ProfileMessage.BackupVerifyFailed) },
                ) {
                    val healthBefore: BackupHealth = backupController.health.value
                    val message: ProfileMessage = backupVerifier.verifyLatest().toProfileMessage()
                    outbox.post(
                        ProfileEffect.Notify(message) {
                            !backupController.health.value.hasSnapshotNewerThan(healthBefore)
                        },
                    )
                }

                else -> outbox.post(ProfileEffect.Notify(refusal))
            }

            is ProfileIntent.ThemeChosen -> themeSetting.choose(action.choice)

            ProfileIntent.AcknowledgeBackupDestination ->
                backupController.acknowledgeDestination(requestCycle = currentState.op == ProfileOp.None)

            ProfileIntent.SignOut -> launchOp(ProfileOp.SigningOut, onDomainError) {
                outbox.post(ProfileEffect.Notify(signOut().toProfileMessage()))
            }

            ProfileIntent.DeleteAccountConfirmed -> launchOp(ProfileOp.DeletingAccount, onDomainError) {
                deleteUserAccount()
                outbox.post(ProfileEffect.Notify(ProfileMessage.AccountDeleted))
            }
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

private fun Flow<Long?>.unobservedOnFailure(logger: DiagnosticsLogger): Flow<Long?> = catch { e ->
    if (e is CancellationException) throw e
    logger.warn(
        "could not observe local changes for the Perfil backup row; the row keeps following the session " +
            "and the backup health, and stops recomputing on a saved movement",
        e,
    )
    emit(null)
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

private fun BackupVerification.toProfileMessage(): ProfileMessage = when (this) {
    BackupVerification.NoSnapshots -> ProfileMessage.BackupNotVerified(pairsInspected = 0)
    is BackupVerification.Verified -> ProfileMessage.BackupVerified(this)
    is BackupVerification.NothingVerified -> ProfileMessage.BackupNotVerified(pairsInspected)
}

private suspend fun resolveBackupRow(
    sessionUiState: SessionUiState,
    health: BackupHealth,
    backingUp: Boolean,
    getBackupStaleness: GetBackupStalenessUseCase,
    logger: DiagnosticsLogger,
): BackupRowUi {
    val failing: Boolean = health.consecutiveFailures > 0
    val mark: BackupMark? = health.mark
    return when {
        sessionUiState !is SessionUiState.SignedIn -> BackupRowUi.NeedsAccount

        !health.canUploadToDestination -> BackupRowUi.DisclosurePending

        backingUp -> BackupRowUi.BackingUp

        mark == null ->
            if (failing) BackupRowUi.Failed(health.lastFailureReason, LastSnapshot.None) else BackupRowUi.Never

        else -> snapshotRow(mark, failing, health.lastFailureReason, getBackupStaleness, logger)
    }
}

@Suppress("TooGenericExceptionCaught")
private suspend fun snapshotRow(
    mark: BackupMark,
    failing: Boolean,
    reason: BackupFailureReason?,
    getBackupStaleness: GetBackupStalenessUseCase,
    logger: DiagnosticsLogger,
): BackupRowUi {
    val staleness: BackupStaleness = try {
        getBackupStaleness(mark)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logger.warn(
            "could not read backup staleness for the Perfil row; the last backup mark is " +
                "$mark and the row falls back to an undated snapshot rather than " +
                "claiming a health it could not determine",
            e,
        )
        return if (failing) BackupRowUi.Failed(reason, LastSnapshot.AgeUnknown) else BackupRowUi.Unreadable
    }
    val snapshot: LastSnapshot = LastSnapshot.DaysAgo(days = staleness.daysSinceLastBackup, isStale = staleness.isStale)
    return when {
        failing -> BackupRowUi.Failed(reason, snapshot)
        staleness.isStale -> BackupRowUi.Stale(staleness.daysSinceLastBackup)
        else -> BackupRowUi.UpToDate(staleness.daysSinceLastBackup)
    }
}

private fun backupFileName(today: LocalDate): String = "justchill-backup-$today.json"

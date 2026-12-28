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
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupStaleness
import com.emm.justchill.core.domain.shared.backup.BackupVerification
import com.emm.justchill.core.domain.shared.backup.BackupVerifier
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.GetBackupStalenessUseCase
import com.emm.justchill.core.domain.shared.backup.ImportDataUseCase
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.toBackupFailureReason
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.ExportTransactionsCsvUseCase
import com.emm.justchill.core.domain.transaction.TransactionsCsv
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

@Suppress("LongParameterList")
class ProfileViewModel(
    private val backupRepository: BackupRepository,
    private val importData: ImportDataUseCase,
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
                }
            }

            ProfileIntent.ExportRequested -> exportRequested()

            is ProfileIntent.CsvExport -> onCsvExportIntent(intent)

            is ProfileIntent.ExportFinished -> exportFinished(intent.saved)

            is ProfileIntent.ImportJson -> importFromJson(intent.json)

            is ProfileIntent.DialogChange -> changeDialog(intent.dialog)

            is ProfileIntent.ActionOfADialog -> closeDialogAndRun(intent)
        }
    }

    private fun closeDialogAndRun(action: ProfileIntent.ActionOfADialog) {
        updateState { copy(dialog = ProfileDialog.None) }
        when (action) {
            ProfileIntent.BackUpNow -> backUpNow()

            ProfileIntent.VerifyBackup -> verifyBackup()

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
        updateStateThenTellCsvFailureWithNoSheet { withDialog(if (isRefused) ProfileDialog.None else dialog) }
        if (isRefused) outbox.post(ProfileEffect.Notify(ProfileMessage.OperationInProgress))
    }

    private fun backUpNow() {
        val refusal: ProfileMessage? = when {
            currentState.op != ProfileOp.None -> ProfileMessage.OperationInProgress
            currentState.session !is SessionUiState.SignedIn -> ProfileMessage.BackupNeedsAccount
            currentState.backupRow == BackupRowUi.DisclosurePending -> ProfileMessage.BackupNeedsDisclosure
            else -> null
        }
        if (refusal == null) {
            backupController.requestBackup(manual = true)
        } else {
            outbox.post(ProfileEffect.Notify(refusal))
        }
    }

    private fun verifyBackup() {
        val refusal: ProfileMessage? = when {
            currentState.op != ProfileOp.None -> ProfileMessage.OperationInProgress
            currentState.session !is SessionUiState.SignedIn -> ProfileMessage.BackupNeedsAccount
            else -> null
        }
        if (refusal != null) {
            outbox.post(ProfileEffect.Notify(refusal))
            return
        }
        launchOp(
            op = ProfileOp.VerifyingBackup,
            onError = { ProfileEffect.Notify(ProfileMessage.BackupVerifyFailed) },
        ) {
            val healthBefore: BackupHealth = backupController.health.value
            val message: ProfileMessage = backupVerifier.verifyLatest().toProfileMessage()
            outbox.post(
                ProfileEffect.Notify(message) { !backupController.health.value.hasSnapshotNewerThan(healthBefore) },
            )
        }
    }

    private fun launchOp(op: ProfileOp, onError: (DomainException) -> ProfileEffect?, block: suspend () -> Unit) {
        if (currentState.op != ProfileOp.None) {
            outbox.post(ProfileEffect.Notify(ProfileMessage.OperationInProgress))
            return
        }
        updateState { copy(op = op) }
        launchSafe(onError = onError) {
            try {
                block()
            } finally {
                updateState { copy(op = ProfileOp.None) }
            }
        }
    }

    private fun exportRequested() = launchOp(
        op = ProfileOp.Exporting,
        onError = onDomainError,
    ) {
        val json: String = backupRepository.exportToJson(
            exportedAt = clock.now().toEpochMilliseconds(),
            appVersion = appVersion,
        )
        outbox.post(ProfileEffect.ExportReady(fileName = backupFileName(todayFlow.today()), json = json))
    }

    private fun exportFinished(saved: Boolean) {
        if (saved) {
            localExportHistory.recordExport()
            updateState { copy(lastExport = localExportHistory.toLastExportUi(todayFlow.today())) }
        }
        outbox.post(ProfileEffect.Notify(if (saved) ProfileMessage.ExportDone else ProfileMessage.ExportFailed))
    }

    private fun onCsvExportIntent(intent: ProfileIntent.CsvExport) {
        when (intent) {
            is ProfileIntent.CsvExportRequested -> launchOp(
                op = ProfileOp.Exporting,
                onError = {
                    updateStateThenTellCsvFailureWithNoSheet { withCsvFailure(intent.scope) }
                    null
                },
            ) {
                updateState { copy(csvFailure = null) }
                val csv: TransactionsCsv = exportTransactionsCsv(intent.scope)
                updateStateThenTellCsvFailureWithNoSheet { withDialog(ProfileDialog.None) }
                outbox.post(ProfileEffect.CsvReady(intent.scope, csv.fileName, csv.content))
            }

            is ProfileIntent.CsvShareFailed -> updateStateThenTellCsvFailureWithNoSheet { withCsvFailure(intent.scope) }

            ProfileIntent.CsvFailureShown -> updateState { copy(csvFailure = csvFailure?.copy(isShown = true)) }
        }
    }

    private fun updateStateThenTellCsvFailureWithNoSheet(change: ProfileUiState.() -> ProfileUiState) {
        updateState(change)
        if (!currentState.hasCsvFailureWithNoSheet) return
        updateState { copy(csvFailure = null) }
        outbox.post(ProfileEffect.Notify(ProfileMessage.CsvExportFailed))
    }

    private fun importFromJson(json: String) = launchOp(
        op = ProfileOp.Importing,
        onError = { e ->
            when (e) {
                is DomainException.ValidationError -> ProfileEffect.ShowError(e)
                else -> ProfileEffect.Notify(ProfileMessage.ImportFailed)
            }
        },
    ) {
        val stats: ImportStats = importData(json)
        outbox.post(
            ProfileEffect.Notify(
                ProfileMessage.ImportDone(
                    transactions = stats.transactions,
                    recurring = stats.recurring,
                    loans = stats.loans,
                    loanPayments = stats.loanPayments,
                ),
            ),
        )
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
    val lastSuccessfulBackupAt: Long? = health.lastSuccessfulBackupAt
    return when {
        sessionUiState !is SessionUiState.SignedIn -> BackupRowUi.NeedsAccount

        !health.canUploadToDestination -> BackupRowUi.DisclosurePending

        backingUp -> BackupRowUi.BackingUp

        lastSuccessfulBackupAt == null ->
            if (failing) BackupRowUi.Failed(health.lastFailureReason, LastSnapshot.None) else BackupRowUi.Never

        else -> snapshotRow(lastSuccessfulBackupAt, failing, health.lastFailureReason, getBackupStaleness, logger)
    }
}

@Suppress("TooGenericExceptionCaught")
private suspend fun snapshotRow(
    lastSuccessfulBackupAt: Long,
    failing: Boolean,
    reason: BackupFailureReason?,
    getBackupStaleness: GetBackupStalenessUseCase,
    logger: DiagnosticsLogger,
): BackupRowUi {
    val staleness: BackupStaleness = try {
        getBackupStaleness(lastSuccessfulBackupAt)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logger.warn(
            "could not read backup staleness for the Perfil row; the last-backup watermark is " +
                "$lastSuccessfulBackupAt and the row falls back to an undated snapshot rather than " +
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

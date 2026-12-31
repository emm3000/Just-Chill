package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.ExportTransactionsCsvUseCase
import com.emm.justchill.core.domain.transaction.TransactionsCsv
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.feature.profile.replace.PhoneFile
import kotlinx.coroutines.flow.onEach

class ProfileViewModel(
    private val phoneFileExport: PhoneFileExport,
    private val rows: ProfileRowsReader,
    private val exportTransactionsCsv: ExportTransactionsCsvUseCase,
    private val themeSetting: ThemeSetting,
) : MviViewModel<ProfileUiState, ProfileIntent, ProfileEffect>(
    ProfileUiState(
        lastExport = phoneFileExport.lastOne(),
        driveCopyLine = rows.driveCopyLine(),
        theme = themeSetting.choice.value,
    ),
) {
    private val outbox = ProfileEffectOutbox(send = ::sendEffect)

    private val onDomainError: (DomainException) -> ProfileEffect = ProfileEffect::ShowError

    private val limitRead = RestartableRead {
        rows.limitOfThisMonth()
            .onEach { amount: Money? -> updateState { copy(monthlyLimit = MonthlyLimitUi.Answered(amount)) } }
            .launchSafeIn(
                onError = {
                    updateState { copy(monthlyLimit = monthlyLimit.afterFailure()) }
                    null
                },
            )
    }

    private val categoriesRead = RestartableRead {
        rows.categoryCount()
            .onEach { count: Int -> updateState { copy(categoryCount = count, hasCategoryReadFailed = false) } }
            .launchSafeIn(
                onError = { error: DomainException ->
                    updateState { copy(hasCategoryReadFailed = true) }
                    outbox.post(ProfileEffect.ShowReadError(error))
                    null
                },
            )
    }

    private val accountsRead = RestartableRead {
        rows.accountNames()
            .onEach { names: List<String> -> updateState { copy(accountNames = names, hasAccountReadFailed = false) } }
            .launchSafeIn(
                onError = {
                    updateState { copy(hasAccountReadFailed = true) }
                    null
                },
            )
    }

    init {
        phoneFileExport.lastOneAsDaysPass()
            .onEach { last: LastExportUi -> updateState { copy(lastExport = last) } }
            .launchSafeIn(onError = onDomainError)

        themeSetting.choice
            .onEach { choice: ThemeChoice -> updateState { copy(theme = choice) } }
            .launchSafeIn(onError = onDomainError)
    }

    override fun onIntent(intent: ProfileIntent) {
        when (intent) {
            is ProfileIntent.ScreenVisibilityChanged -> {
                outbox.onVisibilityChanged(intent.isShown)
                if (intent.isShown) {
                    updateState { copy(lastExport = phoneFileExport.lastOne(), driveCopyLine = rows.driveCopyLine()) }
                    limitRead.restartIfStopped()
                    categoriesRead.restartIfStopped()
                    accountsRead.restartIfStopped()
                }
            }

            ProfileIntent.ExportRequested -> if (!currentState.isChoosingFile) {
                launchExport(onDomainError) { prepareExport() }
            }

            is ProfileIntent.CsvExport -> onCsvExportIntent(intent)

            is ProfileIntent.ExportFinished -> exportFinished(intent.result)

            is ProfileIntent.DialogChange -> changeDialog(intent.dialog)

            is ProfileIntent.ThemeChosen -> {
                updateState { copy(dialog = ProfileDialog.None) }
                themeSetting.choose(intent.choice)
            }
        }
    }

    private fun changeDialog(dialog: ProfileDialog) {
        val isRefused: Boolean = dialog != ProfileDialog.None && currentState.isExporting
        updateStateThenTellCsvFailureWithNoSheet { withDialog(if (isRefused) ProfileDialog.None else dialog) }
        if (isRefused) outbox.post(ProfileEffect.Notify(ProfileMessage.OperationInProgress))
    }

    private fun launchExport(onError: (DomainException) -> ProfileEffect?, block: suspend () -> Unit) {
        if (currentState.isExporting) {
            outbox.post(ProfileEffect.Notify(ProfileMessage.OperationInProgress))
            return
        }
        updateState { copy(isExporting = true) }
        launchSafe(onError = onError) {
            try {
                block()
            } finally {
                updateState { copy(isExporting = false) }
            }
        }
    }

    private suspend fun prepareExport() {
        val file: PhoneFile = phoneFileExport.write()
        updateState { copy(isChoosingFile = outbox.isShown) }
        outbox.post(ProfileEffect.ExportReady(fileName = file.name, json = file.json))
    }

    private fun exportFinished(result: FileSaveResult) {
        updateState { copy(isChoosingFile = false) }
        if (result == FileSaveResult.Saved) {
            phoneFileExport.recordSaved()
            updateState { copy(lastExport = phoneFileExport.lastOne()) }
        }
        result.toProfileMessage()?.let { message -> outbox.post(ProfileEffect.Notify(message)) }
    }

    private fun onCsvExportIntent(intent: ProfileIntent.CsvExport) {
        when (intent) {
            ProfileIntent.CsvExportRequested -> launchExport(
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
}

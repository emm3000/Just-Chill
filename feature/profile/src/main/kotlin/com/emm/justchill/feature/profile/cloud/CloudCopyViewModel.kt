package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.feature.profile.identity.toSessionUiState
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

class CloudCopyViewModel(
    getSessionStatus: GetSessionStatusUseCase,
    private val cloudCopyReader: CloudCopyReader,
    private val backupController: BackupController,
) : MviViewModel<CloudCopyUiState, CloudCopyIntent, Nothing>(CloudCopyUiState()) {

    private val consentAfterSignIn = ConsentAfterSignIn(
        status = state.map { it.status },
        launch = { wait: suspend () -> Unit -> launchSafe(onError = { null }) { wait() } },
        askIfMissing = { updateState { askingConsent() } },
    )

    private val statusRead = RestartableRead {
        cloudCopyReader()
            .onEach { status: CloudCopyStatus -> updateState { withStatus(status) } }
            .launchSafeIn(
                onError = {
                    updateState { withStatus(CloudCopyStatus.Unreadable) }
                    null
                },
            )
    }

    init {
        getSessionStatus()
            .onEach { session: SessionStatus -> updateState { copy(session = session.toSessionUiState()) } }
            .launchSafeIn(onError = { null })
    }

    override fun onIntent(intent: CloudCopyIntent) {
        when (intent) {
            CloudCopyIntent.CopyClicked -> backupController.requestBackup(manual = true)

            CloudCopyIntent.ReadAgainClicked -> {
                cloudCopyReader.readAgain()
                statusRead.restartIfStopped()
            }

            CloudCopyIntent.BackFromSignIn -> consentAfterSignIn.askOnceSignedIn()

            CloudCopyIntent.ConsentReviewed -> updateState { askingConsent() }

            CloudCopyIntent.ConsentGiven -> {
                updateState { copy(isAskingConsent = false) }
                backupController.acknowledgeDestination(requestCycle = true)
            }

            CloudCopyIntent.ConsentPostponed -> updateState { copy(isAskingConsent = false) }
        }
    }
}

package com.emm.justchill.feature.profile.identity

import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.DeleteUserAccountUseCase
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.flow.onEach

class IdentityViewModel(
    getSessionStatus: GetSessionStatusUseCase,
    private val authRepository: AuthRepository,
    private val deleteUserAccount: DeleteUserAccountUseCase,
    backupAvailability: BackupAvailability,
) : MviViewModel<IdentityUiState, IdentityIntent, IdentityEffect>(
    IdentityUiState(isCloudBackupAvailable = backupAvailability.isAvailable),
) {

    private var hasLeft: Boolean = false

    init {
        getSessionStatus()
            .onEach { status: SessionStatus ->
                updateState { copy(session = status.toSessionUiState()) }
                if (isSessionOver() && !currentState.isBusy) leave(notice = null)
            }
            .launchSafeIn(onError = { error: DomainException -> IdentityEffect.Tell(IdentityNotice.NotDone(error)) })
    }

    override fun onIntent(intent: IdentityIntent) {
        when (intent) {
            IdentityIntent.SignOutClicked -> if (!currentState.isBusy) closeSession()

            IdentityIntent.DeleteClicked ->
                if (!currentState.isBusy) updateState { copy(operation = IdentityOperation.Deletion()) }

            IdentityIntent.DeleteConfirmed -> {
                val deletion: IdentityOperation = currentState.operation
                if (deletion is IdentityOperation.Deletion && !deletion.isRunning) delete(deletion)
            }

            IdentityIntent.DeleteDismissed ->
                if (!currentState.isBusy) updateState { copy(operation = IdentityOperation.None) }
        }
    }

    private fun closeSession() {
        updateState { copy(operation = IdentityOperation.SigningOut) }
        launchSafe(
            onError = { error: DomainException ->
                updateState { copy(operation = IdentityOperation.None) }
                tellOrLeaveWith(IdentityNotice.NotDone(error))
                null
            },
        ) {
            leave(authRepository.signOut().toNotice())
        }
    }

    private fun delete(deletion: IdentityOperation.Deletion) {
        updateState { copy(operation = deletion.started()) }
        launchSafe(
            onError = { error: DomainException ->
                updateState { copy(operation = deletion.failed(error.toIdentityMessage(isCloudBackupAvailable))) }
                if (isSessionOver()) leave(IdentityNotice.NotDone(error))
                null
            },
        ) {
            deleteUserAccount()
            leave(IdentityNotice.IdentityDeleted)
        }
    }

    private fun tellOrLeaveWith(notice: IdentityNotice) {
        if (isSessionOver()) leave(notice) else sendEffect(IdentityEffect.Tell(notice))
    }

    private fun leave(notice: IdentityNotice?) {
        if (hasLeft) return
        hasLeft = true
        sendEffect(IdentityEffect.Leave(notice))
    }

    private fun isSessionOver(): Boolean = currentState.session == SessionUiState.SignedOut
}

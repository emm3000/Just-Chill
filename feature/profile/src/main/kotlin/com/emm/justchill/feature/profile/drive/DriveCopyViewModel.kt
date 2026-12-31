package com.emm.justchill.feature.profile.drive

import android.app.PendingIntent
import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import com.emm.justchill.core.domain.shared.backup.LedgerCopier
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.TimeZone

class DriveCopyViewModel(
    private val memory: DriveCopyMemory,
    private val copier: LedgerCopier,
    private val copies: DriveCopies,
    private val isUntouched: CheckUntouchedLedgerUseCase,
    private val google: GoogleDriveAccess,
    private val todayFlow: TodayFlow,
    private val zone: TimeZone,
    private val scopeThatOutlivesThePage: CoroutineScope,
) : MviViewModel<DriveCopyUiState, DriveCopyIntent, DriveCopyEffect>(DriveCopyUiState()) {

    private var reading: Job? = null

    init {
        copier.isCopying.onEach { readPage() }.launchSafeIn(onError = { null })
    }

    override fun onIntent(intent: DriveCopyIntent) {
        when (intent) {
            DriveCopyIntent.ScreenShown -> readPage()

            DriveCopyIntent.RetryClicked -> {
                updateState { copy(page = DriveCopyPage.Reading) }
                readPage()
            }

            DriveCopyIntent.ConnectClicked -> {
                updateState { copy(isConnecting = true) }
                turnOnIfPermitted { screen: PendingIntent -> sendEffect(DriveCopyEffect.OpenGoogle(screen)) }
            }

            DriveCopyIntent.GoogleClosed -> turnOnIfPermitted { updateState { copy(isConnecting = false) } }

            DriveCopyIntent.CopyNowClicked -> copyNow()

            DriveCopyIntent.TurnOffClicked -> {
                memory.turnOff()
                readPage()
                sendEffect(DriveCopyEffect.TellTurnedOff)
            }

            DriveCopyIntent.DeleteClicked -> askBeforeDeleting()

            DriveCopyIntent.DeletionConfirmed -> deleteEveryCopy()

            DriveCopyIntent.DeletionDismissed -> updateState { copy(deletion = null) }
        }
    }

    private fun readPage(): Job {
        reading?.cancel()
        val newReading: Job = launchSafe(
            onError = {
                updateState { copy(page = DriveCopyPage.Unreadable) }
                null
            },
        ) {
            val page: DriveCopyPage = currentPage()
            updateState { copy(page = page) }
        }
        reading = newReading
        return newReading
    }

    private suspend fun currentPage(): DriveCopyPage {
        if (!memory.isOn) return DriveCopyPage.Off
        val lastCopy: String? = memory.lastCopyMoment(todayFlow.today(), zone)
        return when {
            copier.isCopying.value -> DriveCopyPage.Copying(lastCopy)
            isUntouched() -> DriveCopyPage.NothingToKeep(lastCopy)
            else -> DriveCopyPage.Waiting(lastCopy, isUpToDate = !copier.isCopyPending(), memory.lastFailure)
        }
    }

    private fun turnOnIfPermitted(onPermissionMissing: (PendingIntent) -> Unit) {
        launchSafe(
            onError = { failure: DomainException ->
                updateState { copy(isConnecting = false) }
                DriveCopyEffect.TellGoogleFailed(failure)
            },
        ) {
            val screen: PendingIntent? = google.screenIfPermissionIsMissing()
            if (screen == null) turnOnAndCopy() else onPermissionMissing(screen)
        }
    }

    private suspend fun turnOnAndCopy() {
        memory.turnOn()
        readPage().join()
        updateState { copy(isConnecting = false) }
        copyNow()
    }

    private fun copyNow() {
        val page: DriveCopyPage.Waiting = currentState.page as? DriveCopyPage.Waiting ?: return
        reading?.cancel()
        updateState { copy(page = DriveCopyPage.Copying(page.lastCopy)) }
        launchSafe(
            onError = {
                readPage()
                null
            },
        ) {
            finishEvenIfThePageIsLeft { copier.copyNow() }
            readPage()
        }
    }

    private fun askBeforeDeleting() {
        updateState { copy(isCountingCopies = true) }
        launchSafe(
            onError = { failure: DomainException ->
                updateState { copy(isCountingCopies = false) }
                readPageAfter(failure)
                DriveCopyEffect.TellGoogleFailed(failure)
            },
        ) {
            val copyCount: Int = copies.all().size
            val question: DriveCopyDeletion? = if (copyCount == 0) null else DriveCopyDeletion(copyCount)
            updateState { copy(isCountingCopies = false, deletion = question) }
            if (question == null) {
                memory.forgetLastCopy()
                readPage()
                sendEffect(DriveCopyEffect.TellNoCopies)
            }
        }
    }

    private fun deleteEveryCopy() {
        updateState { copy(deletion = deletion?.copy(isRunning = true, failure = null)) }
        launchSafe(
            onError = { failure: DomainException ->
                updateState {
                    copy(deletion = deletion?.copy(isRunning = false, failure = deletionFailureText(failure)))
                }
                readPageAfter(failure)
                null
            },
        ) {
            finishEvenIfThePageIsLeft { copier.turnOffAndDeleteEveryCopy() }
            updateState { copy(deletion = null) }
            readPage()
            sendEffect(DriveCopyEffect.TellCopiesDeleted)
        }
    }

    private fun readPageAfter(failure: DomainException) {
        if (failure is DomainException.DriveAccessLost) memory.recordFailure(DriveCopyFailure.AccessLost)
        readPage()
    }

    private suspend fun finishEvenIfThePageIsLeft(work: suspend () -> Unit): Unit =
        scopeThatOutlivesThePage.async { work() }.await()
}

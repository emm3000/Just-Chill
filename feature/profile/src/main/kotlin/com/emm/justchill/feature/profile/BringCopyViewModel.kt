package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import com.emm.justchill.core.domain.shared.backup.SnapshotFileReader
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.feature.profile.replace.CopyReplacement
import com.emm.justchill.feature.profile.replace.LandedCopy
import com.emm.justchill.feature.profile.replace.PhoneFile
import com.emm.justchill.feature.profile.replace.ReplaceFailure
import com.emm.justchill.feature.profile.replace.ReplaceQuestion
import com.emm.justchill.feature.profile.replace.ReplaceStep
import com.emm.justchill.feature.profile.replace.toReplaceFailure
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class BringCopyViewModel(
    private val fileReader: SnapshotFileReader,
    previewRestore: PreviewRestoreUseCase,
    private val restoreSnapshot: RestoreSnapshotUseCase,
    private val backupController: BackupController,
    private val phoneFileExport: PhoneFileExport,
    todayFlow: TodayFlow,
    backupAvailability: BackupAvailability,
) : MviViewModel<BringCopyUiState, BringCopyIntent, BringCopyEffect>(
    BringCopyUiState(isCloudBackupAvailable = backupAvailability.isAvailable),
) {
    private val copyReplacement = CopyReplacement(
        previewRestore = previewRestore,
        today = todayFlow::today,
        show = { question: ReplaceQuestion -> updateState { copy(sheet = BringCopySheet.Replace(question)) } },
        land = { landed: LandedCopy ->
            updateState { copy(sheet = BringCopySheet.None) }
            sendEffect(BringCopyEffect.CopyLanded(landed))
        },
    )

    private val turn: Mutex = Mutex()
    private var isShown: Boolean = true

    override fun onIntent(intent: BringCopyIntent) {
        when (intent) {
            is BringCopyIntent.ScreenVisibilityChanged -> isShown = intent.isShown

            BringCopyIntent.ChooseFileClicked -> if (!currentState.isChoosingFile) chooseFile()

            BringCopyIntent.PickerClosed -> updateState { copy(isChoosingFile = false) }

            is BringCopyIntent.FilePicked ->
                launchInTurn(onError = { BringCopyEffect.Notify(ProfileMessage.ImportFailed) }) { bring(intent.text) }

            is BringCopyIntent.FileRefused -> refuse(intent.reason)

            BringCopyIntent.SheetDismissed -> closeSheet()

            is BringCopyIntent.PhoneFileFinished -> onPhoneFileFinished(intent.result)

            is BringCopyIntent.AnswerToTheQuestion -> onAnswer(intent)
        }
    }

    private fun chooseFile() {
        closeSheet()
        if (turn.isLocked || backupController.isBackingUp.value) {
            sendEffect(BringCopyEffect.Notify(ProfileMessage.OperationInProgress))
        } else {
            updateState { copy(isChoosingFile = true) }
            sendEffect(BringCopyEffect.PickFile)
        }
    }

    private suspend fun bring(text: String) {
        updateState { copy(isBringing = true) }
        try {
            val file: SnapshotFile = fileReader.read(text)
            file.refusal()?.let(::refuse)
            if (file is SnapshotFile.Copy) {
                copyReplacement.bring(file.snapshot) { shown: PreviewedLedger -> restoreSnapshot(file.snapshot, shown) }
            }
        } finally {
            updateState { copy(isBringing = false) }
        }
    }

    private fun refuse(reason: RefusedFile) {
        updateState { copy(sheet = BringCopySheet.FileRefused(reason)) }
    }

    private fun closeSheet() {
        copyReplacement.letGo()
        updateState { copy(sheet = BringCopySheet.None) }
    }

    private fun onAnswer(intent: BringCopyIntent.AnswerToTheQuestion) {
        val question: ReplaceQuestion = currentState.questionAt(ReplaceStep.Asking) ?: return
        updateState { withQuestion { leavingFor(intent.step) } }
        launchInTurn(
            onError = {
                updateState { withQuestion { askingAgainWithPhoneNotCompared(intent.failure) } }
                null
            },
        ) {
            when (intent) {
                BringCopyIntent.SavePhoneFirstClicked -> savePhoneFirst()
                BringCopyIntent.ReplaceConfirmed -> copyReplacement.confirm(question)
            }
        }
    }

    private suspend fun savePhoneFirst() {
        copyReplacement.holdPhoneBeingSaved()
        val file: PhoneFile = phoneFileExport.write()
        if (isShown) {
            updateState { copy(isChoosingFile = true) }
            sendEffect(BringCopyEffect.PhoneFileReady(file.name, file.json))
        } else {
            updateState { withQuestion { askingAgain(ReplaceFailure.SaveFailed) } }
        }
    }

    private fun onPhoneFileFinished(result: FileSaveResult) {
        updateState { copy(isChoosingFile = false) }
        if (result == FileSaveResult.Saved) phoneFileExport.recordSaved()
        val question: ReplaceQuestion? = currentState.questionAt(ReplaceStep.SavingFirst)
        if (question == null) {
            result.toProfileMessage()
                ?.takeIf { message: ProfileMessage -> isShown || message.isWorthReadingLater() }
                ?.let { message: ProfileMessage -> sendEffect(BringCopyEffect.Notify(message)) }
            return
        }
        launchInTurn(
            onError = {
                val failure: ReplaceFailure = result.toReplaceFailure() ?: ReplaceFailure.PhoneNotRead
                updateState { withQuestion { askingAgainWithPhoneNotCompared(failure) } }
                null
            },
        ) {
            copyReplacement.askAfterSaving(question, result)
        }
    }

    private fun launchInTurn(onError: () -> BringCopyEffect?, block: suspend () -> Unit) {
        launchSafe(onError = { onError() }) {
            turn.withLock {
                backupController.isBackingUp.first { isBackingUp: Boolean -> !isBackingUp }
                block()
            }
        }
    }
}

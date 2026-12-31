package com.emm.justchill.feature.profile

import android.app.PendingIntent
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.CopyOrigin
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.backup.DriveCopyReader
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import com.emm.justchill.core.domain.shared.backup.SnapshotFileReader
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.feature.profile.drive.DriveCopyCatalog
import com.emm.justchill.feature.profile.drive.DriveSearch
import com.emm.justchill.feature.profile.drive.GoogleDriveAccess
import com.emm.justchill.feature.profile.replace.CopyReplacement
import com.emm.justchill.feature.profile.replace.LandedCopy
import com.emm.justchill.feature.profile.replace.PhoneFile
import com.emm.justchill.feature.profile.replace.ReplaceFailure
import com.emm.justchill.feature.profile.replace.ReplaceQuestion
import com.emm.justchill.feature.profile.replace.ReplaceStep
import com.emm.justchill.feature.profile.replace.toReplaceFailure
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class BringCopyViewModel(
    private val fileReader: SnapshotFileReader,
    private val driveCopyReader: DriveCopyReader,
    previewRestore: PreviewRestoreUseCase,
    restoreSnapshot: RestoreSnapshotUseCase,
    private val phoneFileExport: PhoneFileExport,
    private val google: GoogleDriveAccess,
    private val driveCatalog: DriveCopyCatalog,
    availability: BackupAvailability,
    todayFlow: TodayFlow,
) : MviViewModel<BringCopyUiState, BringCopyIntent, BringCopyEffect>(
    BringCopyUiState(isDriveOffered = availability.isAvailable),
) {
    private val copyReplacement = CopyReplacement(
        previewRestore = previewRestore,
        restoreSnapshot = restoreSnapshot,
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

            BringCopyIntent.SearchDriveClicked -> searchDrive { screen: PendingIntent ->
                sendEffect(BringCopyEffect.OpenGoogle(screen))
            }

            BringCopyIntent.GoogleClosed -> searchDrive { updateState { copy(isSearchingDrive = false) } }

            is BringCopyIntent.DriveCopyChosen ->
                launchInTurn(onError = BringCopyEffect::TellGoogleFailed) { bringFromDrive(intent.copy) }

            BringCopyIntent.ChooseFileClicked -> if (!currentState.isChoosingFile) chooseFile()

            BringCopyIntent.PickerClosed -> updateState { copy(isChoosingFile = false) }

            is BringCopyIntent.FilePicked ->
                launchInTurn(onError = { BringCopyEffect.Notify(ProfileMessage.ImportFailed) }) {
                    bring(CopyOrigin.File) { fileReader.read(intent.text) }
                }

            is BringCopyIntent.FileRefused -> refuse(intent.reason, CopyOrigin.File)

            BringCopyIntent.SheetDismissed -> closeSheet()

            is BringCopyIntent.PhoneFileFinished -> onPhoneFileFinished(intent.result)

            is BringCopyIntent.AnswerToTheQuestion -> onAnswer(intent)
        }
    }

    private fun searchDrive(onPermissionMissing: (PendingIntent) -> Unit) {
        updateState { copy(isSearchingDrive = true) }
        launchSafe(
            onError = { failure: DomainException ->
                updateState { copy(isSearchingDrive = false, driveSearch = DriveSearch.Failed(failure)) }
                null
            },
        ) {
            val screen: PendingIntent? = google.screenIfPermissionIsMissing()
            if (screen != null) {
                onPermissionMissing(screen)
            } else {
                val found = DriveSearch.Done(driveCatalog.newestFirst())
                updateState { copy(isSearchingDrive = false, driveSearch = found) }
            }
        }
    }

    private suspend fun bringFromDrive(copy: DriveCopy) {
        updateState { copy(driveCopyOnItsWay = copy) }
        try {
            bring(CopyOrigin.Drive) { driveCopyReader.read(copy) }
        } finally {
            updateState { copy(driveCopyOnItsWay = null) }
        }
    }

    private fun chooseFile() {
        closeSheet()
        if (turn.isLocked) {
            sendEffect(BringCopyEffect.Notify(ProfileMessage.OperationInProgress))
        } else {
            updateState { copy(isChoosingFile = true) }
            sendEffect(BringCopyEffect.PickFile)
        }
    }

    private suspend fun bring(origin: CopyOrigin, read: suspend () -> SnapshotFile) {
        updateState { copy(isBringing = true) }
        try {
            val file: SnapshotFile = read()
            file.refusal()?.let { reason: RefusedFile -> refuse(reason, origin) }
            if (file is SnapshotFile.Copy) copyReplacement.bring(file.snapshot, origin)
        } finally {
            updateState { copy(isBringing = false) }
        }
    }

    private fun refuse(reason: RefusedFile, origin: CopyOrigin) {
        updateState { copy(sheet = BringCopySheet.FileRefused(reason, origin)) }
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

    private fun launchInTurn(onError: (DomainException) -> BringCopyEffect?, block: suspend () -> Unit) {
        launchSafe(onError) {
            turn.withLock { block() }
        }
    }
}

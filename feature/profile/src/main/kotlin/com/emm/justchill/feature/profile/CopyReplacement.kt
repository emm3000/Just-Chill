package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.RestoreOutcome
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import com.emm.justchill.core.domain.shared.backup.SnapshotFileReader
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.RestorePreview
import com.emm.justchill.core.presentation.file.FileSaveResult
import kotlinx.datetime.LocalDate

internal class CopyReplacement(
    private val fileReader: SnapshotFileReader,
    private val previewRestore: PreviewRestoreUseCase,
    private val restoreSnapshot: RestoreSnapshotUseCase,
    private val today: () -> LocalDate,
    private val show: (ProfileDialog) -> Unit,
    private val tell: (ProfileMessage) -> Unit,
) {
    private var copyInHand: DatedSnapshot? = null

    suspend fun open(text: String) {
        when (val file: SnapshotFile = fileReader.read(text)) {
            is SnapshotFile.Copy -> bring(file.snapshot)
            SnapshotFile.Damaged -> show(ProfileDialog.FileRefused(RefusedFile.Damaged))
            SnapshotFile.Empty -> show(ProfileDialog.FileRefused(RefusedFile.Empty))
            SnapshotFile.NotACopy -> show(ProfileDialog.FileRefused(RefusedFile.NotACopy))
            SnapshotFile.FromANewerApp -> show(ProfileDialog.FileRefused(RefusedFile.FromANewerApp))
            SnapshotFile.TooLarge -> show(ProfileDialog.FileRefused(RefusedFile.TooLarge))
        }
    }

    suspend fun confirm(question: ReplaceQuestion) {
        val copy: DatedSnapshot = copyInHand ?: return
        restore(copy, question, failureIfPhoneChanged = ReplaceFailure.PhoneChanged)
    }

    suspend fun askAfterSaving(question: ReplaceQuestion, result: FileSaveResult) {
        val copy: DatedSnapshot = copyInHand ?: return
        val current: RestorePreview = previewRestore(copy)
        if (copyInHand !== copy) return
        val isAsShown: Boolean = current == question.preview
        val hasSaved: Boolean = question.hasSavedPhoneFirst || result == FileSaveResult.Saved
        val again: ReplaceQuestion = question
            .copy(preview = current, hasSavedPhoneFirst = isAsShown && hasSaved)
            .askingAgain(result.toReplaceFailure() ?: ReplaceFailure.PhoneChanged.takeUnless { isAsShown })
        show(ProfileDialog.Replace(again))
    }

    fun letGo() {
        copyInHand = null
    }

    private suspend fun bring(copy: DatedSnapshot) {
        val question = ReplaceQuestion(preview = previewRestore(copy), today = today())
        if (question.preview.isPhoneUntouched) {
            restore(copy, question, failureIfPhoneChanged = null)
        } else {
            ask(copy, question)
        }
    }

    private suspend fun restore(
        copy: DatedSnapshot,
        question: ReplaceQuestion,
        failureIfPhoneChanged: ReplaceFailure?,
    ) {
        when (val outcome: RestoreOutcome = restoreSnapshot(copy, question.preview)) {
            is RestoreOutcome.PhoneChanged -> ask(
                copy = copy,
                question = question.copy(preview = outcome.preview, hasSavedPhoneFirst = false)
                    .askingAgain(failureIfPhoneChanged),
            )

            is RestoreOutcome.Restored -> {
                letGo()
                show(ProfileDialog.None)
                tell(importDone(outcome.stats, copyDay = question.preview.copyTakenAt.date))
            }
        }
    }

    private fun ask(copy: DatedSnapshot, question: ReplaceQuestion) {
        copyInHand = copy
        show(ProfileDialog.Replace(question))
    }

    private fun importDone(stats: ImportStats, copyDay: LocalDate): ProfileMessage = ProfileMessage.ImportDone(
        copyDay = copyDay,
        today = today(),
        movements = stats.transactions,
        debts = stats.loans,
    )
}

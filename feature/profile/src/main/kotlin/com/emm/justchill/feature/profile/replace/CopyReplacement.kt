package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.RestoreOutcome
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import com.emm.justchill.core.domain.shared.backup.SnapshotFileReader
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger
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
    private var inHand: CopyInHand? = null
    private var phoneBeingSaved: PreviewedLedger? = null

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
        val held: CopyInHand = inHand ?: return
        restore(held, question, failureIfPhoneChanged = ReplaceFailure.PhoneChanged)
    }

    suspend fun holdPhoneBeingSaved() {
        val held: CopyInHand = inHand ?: return
        phoneBeingSaved = previewRestore(held.copy, held.shown)
    }

    suspend fun askAfterSaving(question: ReplaceQuestion, result: FileSaveResult) {
        val held: CopyInHand = inHand ?: return
        val inTheFile: PreviewedLedger = phoneBeingSaved ?: held.shown
        val current: PreviewedLedger = previewRestore(held.copy, inTheFile)
        if (inHand !== held) return
        phoneBeingSaved = null
        val isInTheNewFile: Boolean = result == FileSaveResult.Saved && current === inTheFile
        val isInAnEarlierFile: Boolean = held.isShownPhoneSaved && current === held.shown
        ask(
            held = CopyInHand(held.copy, current, isShownPhoneSaved = isInTheNewFile || isInAnEarlierFile),
            question = question.askingAgain(
                result.toReplaceFailure() ?: ReplaceFailure.PhoneChanged.takeUnless { current === held.shown },
            ),
        )
    }

    suspend fun askAgainIfPhoneChanged(question: ReplaceQuestion, isUnanswered: () -> Boolean) {
        val held: CopyInHand = inHand ?: return
        val current: PreviewedLedger = previewRestore(held.copy, held.shown)
        if (current === held.shown || inHand !== held || !isUnanswered()) return
        ask(
            held = CopyInHand(held.copy, current, isShownPhoneSaved = false),
            question = question.askingAgain(ReplaceFailure.PhoneChanged),
        )
    }

    fun letGo() {
        inHand = null
        phoneBeingSaved = null
    }

    private suspend fun bring(copy: DatedSnapshot) {
        val held = CopyInHand(copy, shown = previewRestore(copy), isShownPhoneSaved = false)
        val question = ReplaceQuestion(preview = held.shown.preview, today = today())
        if (question.preview.isPhoneUntouched) {
            restore(held, question, failureIfPhoneChanged = null)
        } else {
            ask(held, question)
        }
    }

    private suspend fun restore(held: CopyInHand, question: ReplaceQuestion, failureIfPhoneChanged: ReplaceFailure?) {
        when (val outcome: RestoreOutcome = restoreSnapshot(held.copy, held.shown)) {
            is RestoreOutcome.PhoneChanged -> ask(
                held = CopyInHand(held.copy, outcome.phone, isShownPhoneSaved = false),
                question = question.askingAgain(failureIfPhoneChanged),
            )

            is RestoreOutcome.Restored -> {
                letGo()
                show(ProfileDialog.None)
                tell(importDone(outcome.stats, copyDay = question.preview.copyTakenAt.date))
            }
        }
    }

    private fun ask(held: CopyInHand, question: ReplaceQuestion) {
        inHand = held
        show(
            ProfileDialog.Replace(
                question.copy(preview = held.shown.preview, hasSavedPhoneFirst = held.isShownPhoneSaved),
            ),
        )
    }

    private fun importDone(stats: ImportStats, copyDay: LocalDate): ProfileMessage = ProfileMessage.ImportDone(
        copyDay = copyDay,
        today = today(),
        movements = stats.transactions,
        debts = stats.loans,
    )
}

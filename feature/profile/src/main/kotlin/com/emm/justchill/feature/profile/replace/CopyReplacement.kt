package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.domain.shared.backup.CopyOrigin
import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.RestoreOutcome
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger
import com.emm.justchill.core.presentation.file.FileSaveResult
import kotlinx.datetime.LocalDate

internal class CopyReplacement(
    private val previewRestore: PreviewRestoreUseCase,
    private val restoreSnapshot: RestoreSnapshotUseCase,
    private val today: () -> LocalDate,
    private val show: (ReplaceQuestion) -> Unit,
    private val land: (LandedCopy) -> Unit,
) {
    private var inHand: CopyInHand? = null
    private var phoneBeingSaved: PreviewedLedger? = null

    suspend fun bring(copy: DatedSnapshot, origin: CopyOrigin) {
        val held = CopyInHand(copy, origin, shown = previewRestore(copy), isShownPhoneSaved = false)
        val question = ReplaceQuestion(preview = held.shown.preview, today = today())
        if (question.preview.isPhoneUntouched && question.preview.unreadRowsOfCopy == 0) {
            replacePhone(held, question, failureIfPhoneChanged = null)
        } else {
            ask(held, question)
        }
    }

    suspend fun confirm(question: ReplaceQuestion) {
        val held: CopyInHand = inHand ?: return
        replacePhone(held, question, failureIfPhoneChanged = ReplaceFailure.PhoneChanged)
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
            held = held.shownAgain(current, isShownPhoneSaved = isInTheNewFile || isInAnEarlierFile),
            question = question.askingAgain(
                result.toReplaceFailure() ?: ReplaceFailure.PhoneChanged.takeUnless { current === held.shown },
            ),
        )
    }

    fun letGo() {
        inHand = null
        phoneBeingSaved = null
    }

    private suspend fun replacePhone(
        held: CopyInHand,
        question: ReplaceQuestion,
        failureIfPhoneChanged: ReplaceFailure?,
    ) {
        when (val outcome: RestoreOutcome = restoreSnapshot(held.copy, held.shown, held.origin)) {
            is RestoreOutcome.PhoneChanged -> ask(
                held = held.shownAgain(outcome.phone),
                question = question.askingAgain(failureIfPhoneChanged),
            )

            is RestoreOutcome.Restored -> {
                letGo()
                land(landedCopy(outcome.stats, copyDay = question.preview.copyTakenAt.date, origin = held.origin))
            }
        }
    }

    private fun ask(held: CopyInHand, question: ReplaceQuestion) {
        inHand = held
        show(question.copy(preview = held.shown.preview, hasSavedPhoneFirst = held.isShownPhoneSaved))
    }

    private fun landedCopy(stats: ImportStats, copyDay: LocalDate, origin: CopyOrigin): LandedCopy = LandedCopy(
        copyDay = copyDay,
        today = today(),
        movements = stats.transactions,
        debts = stats.loans,
        origin = origin,
    )
}

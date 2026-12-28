package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.domain.shared.backup.preview.RestorePreview
import kotlinx.datetime.LocalDate

data class ReplaceQuestion(
    val preview: RestorePreview,
    val today: LocalDate,
    val step: ReplaceStep = ReplaceStep.Asking,
    val hasSavedPhoneFirst: Boolean = false,
    val failure: ReplaceFailure? = null,
    val failureCount: Int = 0,
) {

    fun leavingFor(step: ReplaceStep): ReplaceQuestion = copy(step = step, failure = null)

    fun askingAgain(failure: ReplaceFailure?): ReplaceQuestion = copy(
        step = ReplaceStep.Asking,
        failure = failure,
        failureCount = if (failure == null) failureCount else failureCount + 1,
    )

    fun askingAgainWithPhoneNotCompared(failure: ReplaceFailure): ReplaceQuestion =
        askingAgain(failure).copy(hasSavedPhoneFirst = false)
}

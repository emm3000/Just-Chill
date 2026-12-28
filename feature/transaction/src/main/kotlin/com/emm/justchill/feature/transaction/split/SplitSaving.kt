package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.shared.error.ValidationCode

data class SplitSaving(val step: SplitSavingStep = SplitSavingStep.Idle, val failureCount: Int = 0) {

    val isLocked: Boolean get() = step == SplitSavingStep.Running || step == SplitSavingStep.Saved

    val refusal: ValidationCode? get() = (step as? SplitSavingStep.Refused)?.code

    fun started(): SplitSaving = copy(step = SplitSavingStep.Running)

    fun saved(): SplitSaving = copy(step = SplitSavingStep.Saved)

    fun answered(): SplitSaving = copy(step = SplitSavingStep.Idle)

    fun failed(): SplitSaving = SplitSaving(SplitSavingStep.Failed, failureCount + 1)

    fun refusedWith(code: ValidationCode): SplitSaving =
        if (refusal == code) this else SplitSaving(SplitSavingStep.Refused(code), failureCount + 1)
}

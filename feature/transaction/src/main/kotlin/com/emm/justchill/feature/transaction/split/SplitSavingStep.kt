package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.shared.error.ValidationCode

sealed interface SplitSavingStep {

    data object Idle : SplitSavingStep

    data object Running : SplitSavingStep

    data object Saved : SplitSavingStep

    data object Failed : SplitSavingStep

    data class Refused(val code: ValidationCode) : SplitSavingStep
}

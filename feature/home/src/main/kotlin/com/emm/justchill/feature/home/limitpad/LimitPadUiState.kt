package com.emm.justchill.feature.home.limitpad

import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.mvi.UiState

data class LimitPadUiState(
    val read: LimitRead = LimitRead.Reading,
    val typed: TypedAmount = TypedAmount(),
    val attempt: LimitAttempt = LimitAttempt.None,
    val attemptCount: Int = 0,
) : UiState {

    val isSaving: Boolean
        get() = attempt is LimitAttempt.Running
}

package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface EditLoanEffect : UiEffect {
    data object NavigateBack : EditLoanEffect
    data class ShowError(val message: String) : EditLoanEffect
}

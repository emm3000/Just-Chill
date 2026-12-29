package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface AddLoanEffect : UiEffect {

    data class LoanSaved(val loan: SavedLoan, val undo: Undo?) : AddLoanEffect
}

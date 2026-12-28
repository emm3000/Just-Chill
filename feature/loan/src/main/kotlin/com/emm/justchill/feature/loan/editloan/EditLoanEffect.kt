package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface EditLoanEffect : UiEffect {

    data object LoanSaved : EditLoanEffect

    data class LoanDeleted(val deleted: DeletedLoan) : EditLoanEffect

    data object NavigateBack : EditLoanEffect
}

package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.mvi.UiIntent
import kotlinx.datetime.LocalDate

sealed interface EditLoanIntent : UiIntent {
    data class OnPersonNameChange(val value: String) : EditLoanIntent
    data class OnAmountChange(val digits: String) : EditLoanIntent
    data class OnInterestPercentChange(val value: String) : EditLoanIntent
    data class OnDateSelected(val value: LocalDate) : EditLoanIntent
    data class OnNoteChange(val value: String) : EditLoanIntent
    data object Save : EditLoanIntent

    data class OnSheetRequested(val sheet: LoanFormSheet) : EditLoanIntent

    data object OnSheetDismissed : EditLoanIntent
}

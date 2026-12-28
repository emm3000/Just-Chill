package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.mvi.UiIntent
import kotlinx.datetime.LocalDate

sealed interface EditLoanIntent : UiIntent {

    sealed interface LoanEdit : EditLoanIntent

    data class AmountTyped(val amount: Money) : LoanEdit

    data class PersonPicked(val name: String) : LoanEdit

    data class OtherPersonNameChanged(val name: String) : LoanEdit

    data object OtherPersonConfirmed : LoanEdit

    data class DayPicked(val date: LocalDate) : LoanEdit

    data class NoteChanged(val note: String) : LoanEdit

    data class InterestChanged(val percentText: String) : LoanEdit

    data object EditsDiscarded : LoanEdit

    data class SheetRequested(val sheet: EditLoanSheet) : EditLoanIntent

    data object SheetDismissed : EditLoanIntent

    data object SaveClicked : EditLoanIntent

    data object DeleteClicked : EditLoanIntent

    data object BackClicked : EditLoanIntent

    data object LeaveConfirmed : EditLoanIntent

    data object RetryClicked : EditLoanIntent
}

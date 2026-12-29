package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.mvi.UiIntent
import kotlinx.datetime.LocalDate

sealed interface EditLoanIntent : UiIntent {

    sealed interface LoanEdit : EditLoanIntent

    data class AmountTyped(val amount: Money) : LoanEdit

    data class PersonPicked(val name: String) : LoanEdit

    data class OtherPersonConfirmed(val name: String) : LoanEdit

    data class DayPicked(val date: LocalDate) : LoanEdit

    data object EditsDiscarded : LoanEdit

    sealed interface FieldTold : EditLoanIntent

    data class OtherPersonNameChanged(val name: String) : FieldTold

    data class InterestChanged(val percentText: String) : FieldTold

    data class InterestRefused(val percentText: String) : FieldTold

    data class InterestClosed(val percentText: String) : FieldTold

    data class NoteChanged(val note: String) : FieldTold

    data class NoteClosed(val note: String) : FieldTold

    data class SheetRequested(val sheet: EditLoanSheet) : EditLoanIntent

    data object SheetDismissed : EditLoanIntent

    data object SaveClicked : EditLoanIntent

    data object DeleteClicked : EditLoanIntent

    data object BackClicked : EditLoanIntent

    data object LeaveConfirmed : EditLoanIntent

    data object RetryClicked : EditLoanIntent
}

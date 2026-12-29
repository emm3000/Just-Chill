package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.mvi.UiIntent
import kotlinx.datetime.LocalDate

sealed interface AddLoanIntent : UiIntent {

    sealed interface IgnoredWhileSaving : AddLoanIntent

    data class OnKeyPressed(val key: KeypadKey) : IgnoredWhileSaving

    data class OnDirectionChange(val value: LoanDirection) : IgnoredWhileSaving

    data class OnDateSelected(val value: LocalDate) : IgnoredWhileSaving

    data class OnPersonPicked(val name: String) : IgnoredWhileSaving

    data class OnOtherPersonConfirmed(val name: String) : IgnoredWhileSaving

    data class OnSheetRequested(val sheet: AddLoanSheet) : IgnoredWhileSaving

    data class OnInterestChange(val value: String) : AddLoanIntent

    data class OnInterestRefused(val value: String) : AddLoanIntent

    data class OnInterestClosed(val value: String) : AddLoanIntent

    data class OnOtherPersonNameChange(val value: String) : AddLoanIntent

    data class OnNoteChange(val value: String) : AddLoanIntent

    data class OnNoteClosed(val value: String) : AddLoanIntent

    data object OnSheetDismissed : AddLoanIntent

    data object OnRetryClicked : AddLoanIntent

    data object OnResumed : AddLoanIntent

    data object OnPaused : AddLoanIntent
}

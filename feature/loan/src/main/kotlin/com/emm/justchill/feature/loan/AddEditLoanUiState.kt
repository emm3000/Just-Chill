package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.date.DateShortcut
import com.emm.justchill.core.presentation.date.dateShortcutsOf
import com.emm.justchill.core.presentation.format.relativeDayLabel
import com.emm.justchill.core.presentation.mvi.UiState
import kotlinx.datetime.LocalDate

private const val MAX_OFFERED_PEOPLE: Int = 3

data class AddEditLoanUiState(
    val today: LocalDate,
    val isEdit: Boolean = false,
    val personName: String = "",
    val personSuggestions: List<String> = emptyList(),
    val amountDigits: String = "",
    val interestPercentText: String = "",
    val date: LocalDate? = null,
    val note: String = "",
    val isSaveEnabled: Boolean = false,
    val isSaving: Boolean = false,
    val amountError: String? = null,
    val interestError: String? = null,
    val openSheet: LoanFormSheet? = null,
) : UiState {
    val offeredPeople: List<String> get() = personSuggestions.take(MAX_OFFERED_PEOPLE)
    val dateLabel: String get() = relativeDayLabel(pickerDate, today)
    val pickerDate: LocalDate get() = date ?: today
    val dateShortcuts: List<DateShortcut> get() = dateShortcutsOf(today)
}

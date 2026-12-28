package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.format.relativeDayLabel
import com.emm.justchill.core.presentation.mvi.UiState
import kotlinx.datetime.LocalDate

data class AddLoanUiState(
    val today: LocalDate,
    val direction: LoanDirection = LoanDirection.Lent,
    val typed: TypedAmount = TypedAmount(),
    val date: LocalDate? = null,
    val note: String = "",
    val interest: TypedInterest = TypedInterest(),
    val otherPersonName: String = "",
    val knownPeople: KnownPeople = KnownPeople.Loading,
    val takenBack: TakenBackPersonAndHour? = null,
    val attempt: AddLoanAttempt = AddLoanAttempt.None,
    val attemptCount: Int = 0,
    val loanId: LoanId? = null,
    val openSheet: AddLoanSheet? = null,
) : UiState {

    val dateLabel: String get() = date?.let { relativeDayLabel(it, today) } ?: "Hoy"

    val pickerDate: LocalDate get() = date ?: today

    val hasAmount: Boolean get() = typed.money != Money.Zero

    val isSaving: Boolean get() = attempt is AddLoanAttempt.Running || attempt is AddLoanAttempt.Done

    val isAskedForAnotherTooSoon: Boolean get() = attempt == AddLoanAttempt.AlreadyNoted(canNoteAnother = false)

    val people: List<String>
        get() {
            val balances: List<DirectedPersonBalance> = (knownPeople as? KnownPeople.Loaded)?.balances.orEmpty()
            val sameDirectionFirst: List<String> =
                balances.sortedBy { it.direction != direction }.map(DirectedPersonBalance::personName)
            return (listOfNotNull(takenBack?.personName) + sameDirectionFirst).distinctBy(::personKey)
        }

    val peopleNamedLikeTheOther: List<String>
        get() = people.filter { name: String -> personKey(otherPersonName) in personKey(name) }

    val prompt: AddLoanPrompt
        get() = when {
            !hasAmount && attempt is AddLoanAttempt.AmountMissing -> AddLoanPrompt.AmountMissing
            !hasAmount -> AddLoanPrompt.AskAmount
            attempt is AddLoanAttempt.Failed -> AddLoanPrompt.SaveFailed
            attempt is AddLoanAttempt.AlreadyNoted -> AddLoanPrompt.AlreadyNoted
            takenBack != null -> AddLoanPrompt.AskPersonAgain
            else -> AddLoanPrompt.AskPerson
        }
}

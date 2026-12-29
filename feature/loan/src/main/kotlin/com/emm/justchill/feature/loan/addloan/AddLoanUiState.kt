package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.namesTheReader
import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.format.relativeDayLabel
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.feature.loan.TypedInterest
import com.emm.justchill.feature.loan.personchooser.namedLike
import com.emm.justchill.feature.loan.personchooser.namesWithTheirsFirst
import kotlinx.datetime.LocalDate

data class AddLoanUiState(
    val today: LocalDate,
    val direction: LoanDirection = LoanDirection.Lent,
    val typed: TypedAmount = TypedAmount(),
    val date: LocalDate? = null,
    val note: String = "",
    val typedNote: String? = null,
    val interest: TypedInterest = TypedInterest(),
    val otherPersonName: String = "",
    val knownPeople: KnownPeople = KnownPeople.Loading,
    val takenBack: TakenBackPersonAndHour? = null,
    val attempt: AddLoanAttempt = AddLoanAttempt.None,
    val attemptCount: Int = 0,
    val loanId: LoanId? = null,
    val openSheet: AddLoanSheet? = null,
    val isOnScreen: Boolean = false,
) : UiState {

    val dateLabel: String get() = date?.let { relativeDayLabel(it, today) } ?: "Hoy"

    val pickerDate: LocalDate get() = date ?: today

    val noteBeingTyped: String get() = typedNote ?: note

    val hasAmount: Boolean get() = typed.money != Money.Zero

    val isSaving: Boolean get() = attempt is AddLoanAttempt.Running || attempt is AddLoanAttempt.Done

    val isAskedForAnotherTooSoon: Boolean get() = attempt == AddLoanAttempt.AlreadyNoted(canNoteAnother = false)

    val isWaitingUnderItsWords: Boolean
        get() = isOnScreen && isAskedForAnotherTooSoon && when (openSheet) {
            null -> knownPeople != KnownPeople.Loading
            AddLoanSheet.OtherPerson -> true
            AddLoanSheet.Day, AddLoanSheet.Note, AddLoanSheet.Interest -> false
        }

    val people: List<String>
        get() {
            val balances: List<DirectedPersonBalance> = (knownPeople as? KnownPeople.Loaded)?.balances.orEmpty()
            val known: List<String> = balances.namesWithTheirsFirst(direction)
            return (listOfNotNull(takenBack?.personName?.takeUnless(::namesTheReader)) + known).distinctBy(::personKey)
        }

    val peopleNamedLikeTheOther: List<String> get() = people.namedLike(otherPersonName)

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

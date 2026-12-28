package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.split.PersonShare
import com.emm.justchill.core.domain.split.SpendSplit
import com.emm.justchill.core.domain.split.SplitPerson
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.format.matchesSearch
import com.emm.justchill.core.presentation.format.relativeDayLabel
import com.emm.justchill.core.presentation.mvi.UiState
import kotlinx.datetime.LocalDate

private const val MAX_OFFERED_PEOPLE: Int = 3

data class SplitSpendUiState(
    val today: LocalDate,
    val spend: Transaction? = null,
    val categoryName: String? = null,
    val people: List<SplitPerson> = emptyList(),
    val knownPeople: List<PersonBalance> = emptyList(),
    val typedName: String = "",
    val nameError: String? = null,
    val personWithOpenShare: String? = null,
    val failure: String? = null,
    val isSaving: Boolean = false,
) : UiState {

    val split: SpendSplit? get() = spend?.let { SpendSplit(it, categoryName, people) }

    val dateLabel: String get() = spend?.let { relativeDayLabel(it.occurredAt.date, today) }.orEmpty()

    val offeredPeople: List<String>
        get() = knownPeople
            .map(PersonBalance::personName)
            .filter { name: String -> !takesPart(name) && name.matchesSearch(typedName) }
            .take(MAX_OFFERED_PEOPLE)

    val openShare: PersonShare? get() = split?.shares?.find { it.personName == personWithOpenShare }

    val hasCustomShares: Boolean get() = people.any { it.customShare != null }

    val isReady: Boolean get() = split != null && split?.refusal == null

    val isNamePending: Boolean get() = typedName.isNotBlank()

    val pendingName: String? get() = typedName.trim().takeIf { isNamePending && nameError == null }

    val canConfirm: Boolean get() = isReady && !isNamePending && !isSaving

    val error: String? get() = failure ?: refusalWorthSaying?.toUserMessage()

    val spendAmount: Money get() = spend?.amount ?: Money.Zero

    val ownShare: Money get() = split?.ownShare ?: Money.Zero

    private val refusalWorthSaying: ValidationCode?
        get() = split?.refusal?.takeUnless { it == ValidationCode.SplitWithoutPeople }

    fun takesPart(name: String): Boolean = people.any { personKey(it.name) == personKey(name) }
}

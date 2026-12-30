package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.split.PersonShare
import com.emm.justchill.core.domain.split.SpendSplit
import com.emm.justchill.core.domain.split.SplitPerson
import com.emm.justchill.core.domain.transaction.Transaction

sealed interface SplitSpendPage {

    data object Loading : SplitSpendPage

    data object Unreadable : SplitSpendPage

    data object Gone : SplitSpendPage

    data class Splitting(
        val spend: Transaction,
        val accountName: String?,
        val categoryName: String?,
        val knownPeople: List<String>,
        val people: List<SplitPerson> = emptyList(),
        val typed: TypedPerson = TypedPerson(),
        val personWithOpenShare: String? = null,
        val saving: SplitSaving = SplitSaving(),
        val isAskingToLeave: Boolean = false,
    ) : SplitSpendPage {

        val split: SpendSplit get() = SpendSplit(spend, categoryName, people)

        val ownShare: Money get() = Money(split.ownShare.cents.coerceAtLeast(0L))

        val lent: Money get() = split.shares.map(PersonShare::amount).fold(Money.Zero, Money::plus)

        val offeredPeople: List<String>
            get() = knownPeople.filter { name: String -> personKey(typed.name) in personKey(name) }

        val openShare: PersonShare? get() = split.shares.find { it.personName == personWithOpenShare }

        val hasChangedShares: Boolean get() = people.any { it.customShare != null }

        val refusal: ValidationCode?
            get() = saving.refusal ?: split.refusal.takeUnless { it == ValidationCode.SplitWithoutPeople }

        val hasAnswer: Boolean get() = people.isNotEmpty() && refusal == null

        val canSave: Boolean get() = hasAnswer && !typed.isPending && !saving.isLocked

        fun losesSomething(typedName: String): Boolean = people.isNotEmpty() || typedName.isNotBlank()

        fun takesPart(name: String): Boolean = people.any { personKey(it.name) == personKey(name) }
    }
}

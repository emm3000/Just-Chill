package com.emm.justchill.core.domain.split

import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType

private const val NOTE_OF_AN_UNNAMED_SPEND: String = "Gasto compartido"

data class SpendSplit(val spend: Transaction, val categoryName: String?, val people: List<SplitPerson>) {

    val shares: List<PersonShare>
        get() {
            val equalShare: Money = equalShare()
            return people.map { person: SplitPerson -> PersonShare(person.name, person.customShare ?: equalShare) }
        }

    val ownShare: Money
        get() = shares.fold(spend.amount) { left: Money, share: PersonShare -> left - share.amount }

    val refusal: ValidationCode?
        get() = when {
            spend.type != TransactionType.Spend -> ValidationCode.OnlySpendsAreSplit
            people.isEmpty() -> ValidationCode.SplitWithoutPeople
            people.any { it.name.isBlank() } -> ValidationCode.PersonRequired
            people.distinctBy { personKey(it.name) }.size < people.size -> ValidationCode.SplitPersonRepeated
            leftToShareEqually().cents < 0L -> ValidationCode.SplitAboveSpend
            shares.any { it.amount.cents <= 0L } -> ValidationCode.SplitShareMustBePositive
            ownShare.cents <= 0L -> ValidationCode.SplitWithoutOwnShare
            else -> null
        }

    val loanNote: String
        get() = spend.description.trim().ifEmpty { categoryName ?: NOTE_OF_AN_UNNAMED_SPEND }

    private fun equalShare(): Money {
        val reader: Int = 1
        val equalParts: Int = people.count { it.customShare == null } + reader
        return Money(leftToShareEqually().cents.coerceAtLeast(0L) / equalParts)
    }

    private fun leftToShareEqually(): Money =
        people.mapNotNull(SplitPerson::customShare).fold(spend.amount, Money::minus)
}

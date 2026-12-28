package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.ValidationCode

private val oldestFirst: Comparator<LoanBalance> =
    compareBy({ balance: LoanBalance -> balance.loan.lentAt }, { balance: LoanBalance -> balance.loan.id.value })

data class PersonPayment(val loans: LoansWithPerson, val amount: Money) {

    val refusal: ValidationCode?
        get() = when {
            amount.cents <= 0L -> ValidationCode.AmountMustBePositive
            amount.cents > loans.personBalance.cents -> ValidationCode.PaymentExceedsBalance
            else -> null
        }

    val parts: List<PaymentPart>
        get() = if (refusal == null) coverOldestFirst() else emptyList()

    private fun coverOldestFirst(): List<PaymentPart> {
        val openLoans: List<LoanBalance> = loans.balances.filter { it.remaining.cents > 0L }.sortedWith(oldestFirst)
        var left: Money = amount
        return openLoans.map { balance: LoanBalance ->
            val part = PaymentPart(balance.loan, Money(minOf(left.cents, balance.remaining.cents)))
            left -= part.amount
            part
        }.filter { part: PaymentPart -> part.amount.cents > 0L }
    }
}

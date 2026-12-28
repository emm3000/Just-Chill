package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.loan.PersonBalanceUi
import com.emm.justchill.core.presentation.loan.toUi

data class PersonTotalsUi(
    val balance: PersonBalanceUi,
    val principal: String,
    val totalDueWithInterest: String?,
    val paidSoFar: String,
    val paymentRequest: String?,
)

fun List<LoanBalance>.personTotals(): PersonTotalsUi? {
    val loan: Loan = firstOrNull()?.loan ?: return null
    val principal: Money = sumOfMoney { it.loan.principal }
    val totalDue: Money = sumOfMoney { it.loan.totalDue }
    val remaining: Money = sumOfMoney { it.remaining }
    val balance = PersonBalance(
        personKey = loan.personKey,
        personName = loan.personName,
        remaining = remaining,
    )

    return PersonTotalsUi(
        balance = listOf(balance).toUi().single(),
        principal = formatNeutral(principal.format()),
        totalDueWithInterest = if (totalDue == principal) null else formatNeutral(totalDue.format()),
        paidSoFar = formatNeutral(sumOfMoney { it.paidSoFar }.format()),
        paymentRequest = remaining.paymentRequest(),
    )
}

private fun Money.paymentRequest(): String? =
    if (cents > 0L) paymentRequestMessage(formatNeutral(format()), loanName = null) else null

private fun List<LoanBalance>.sumOfMoney(amountOf: (LoanBalance) -> Money): Money =
    fold(Money.Zero) { total: Money, balance: LoanBalance -> total + amountOf(balance) }

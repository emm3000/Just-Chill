package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.Money

data class LoansWithPerson(val personKey: String, val direction: LoanDirection, val balances: List<LoanBalance>) {

    val personBalance: Money
        get() = balances.fold(Money.Zero) { total: Money, balance: LoanBalance -> total + balance.remaining }
}

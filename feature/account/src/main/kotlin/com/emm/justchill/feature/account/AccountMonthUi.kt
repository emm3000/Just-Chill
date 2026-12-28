package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.format.positiveMoneyFormatted

data class AccountMonthUi(val account: Account, val movementCount: Int, val net: String, val netIsPositive: Boolean) {

    val id: String get() = account.accountId.value

    val netTone: AccountNetTone
        get() = when {
            movementCount == 0 -> AccountNetTone.Muted
            netIsPositive -> AccountNetTone.Positive
            else -> AccountNetTone.Neutral
        }
}

enum class AccountNetTone {
    Muted,
    Positive,
    Neutral,
}

internal data class AccountsMonthSlice(
    val month: YearMonth,
    val accounts: List<AccountMonthUi>,
    val spent: String,
    val income: String,
    val net: String,
    val netIsPositive: Boolean,
)

internal fun accountsMonthSlice(
    accounts: List<Account>,
    transactions: List<Transaction>,
    month: YearMonth,
): AccountsMonthSlice {
    val byAccount: Map<AccountId, List<Transaction>> = transactions
        .filter { YearMonth.of(it.occurredAt.date) == month }
        .groupBy { it.accountId }
    val wholeMonth: MonthByDay = MonthByDay(month, transactions)

    return AccountsMonthSlice(
        month = month,
        accounts = accounts.map { account ->
            val own: List<Transaction> = byAccount[account.accountId].orEmpty()
            val net: Money = MonthByDay(month, own).net
            AccountMonthUi(
                account = account,
                movementCount = own.size,
                net = net.positiveMoneyFormatted(),
                netIsPositive = net.cents > 0L,
            )
        },
        spent = wholeMonth.spend.unsigned(),
        income = wholeMonth.income.unsigned(),
        net = wholeMonth.net.positiveMoneyFormatted(),
        netIsPositive = wholeMonth.net.cents > 0L,
    )
}

private fun Money.unsigned(): String = formatNeutral(format())

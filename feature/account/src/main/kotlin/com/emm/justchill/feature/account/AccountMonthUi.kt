package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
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
    val inMonth: List<Transaction> = byAccount.values.flatten()
    val monthNet: Money = inMonth.net()

    return AccountsMonthSlice(
        month = month,
        accounts = accounts.map { account ->
            val own = byAccount[account.accountId].orEmpty()
            val net = own.net()
            AccountMonthUi(
                account = account,
                movementCount = own.size,
                net = net.positiveMoneyFormatted(),
                netIsPositive = net.cents > 0L,
            )
        },
        spent = inMonth.total(TransactionType.Spend).unsigned(),
        income = inMonth.total(TransactionType.Income).unsigned(),
        net = monthNet.positiveMoneyFormatted(),
        netIsPositive = monthNet.cents > 0L,
    )
}

private fun List<Transaction>.net(): Money = fold(Money.Zero) { running, transaction ->
    when (transaction.type) {
        TransactionType.Income -> running + transaction.amount
        TransactionType.Spend -> running - transaction.amount
    }
}

private fun List<Transaction>.total(type: TransactionType): Money =
    filter { it.type == type }.fold(Money.Zero) { running, transaction -> running + transaction.amount }

private fun Money.unsigned(): String = formatNeutral(format())

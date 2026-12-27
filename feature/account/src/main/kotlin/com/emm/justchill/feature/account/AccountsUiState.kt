package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.mvi.UiState

data class AccountsUiState(
    val month: YearMonth,
    val isLoaded: Boolean = false,
    val hasReadFailed: Boolean = false,
    val accounts: List<AccountMonthUi> = emptyList(),
    val monthSpent: String = formatNeutral(Money.Zero.format()),
    val monthIncome: String = formatNeutral(Money.Zero.format()),
    val monthNet: String = formatNeutral(Money.Zero.format()),
    val monthNetIsPositive: Boolean = false,
    val pendingEdit: Account? = null,
    val editName: String = "",
    val pendingDelete: Account? = null,
    val loans: LoansTotalUi = LoansTotalUi(),
) : UiState {

    val isUnreadable: Boolean get() = hasReadFailed && !isLoaded
}

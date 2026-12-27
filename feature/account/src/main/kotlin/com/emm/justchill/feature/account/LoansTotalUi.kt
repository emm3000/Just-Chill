package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral

data class LoansTotalUi(
    val isLoaded: Boolean = false,
    val hasReadFailed: Boolean = false,
    val totalOwed: String = formatNeutral(Money.Zero.format()),
    val totalOwedIsPositive: Boolean = false,
    val people: List<String> = emptyList(),
) {

    val isUnreadable: Boolean get() = hasReadFailed && !isLoaded
}

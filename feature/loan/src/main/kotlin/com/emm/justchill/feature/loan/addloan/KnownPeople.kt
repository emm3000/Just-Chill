package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.core.domain.loan.DirectedPersonBalance

sealed interface KnownPeople {

    data object Loading : KnownPeople

    data class Unread(val isRetrying: Boolean) : KnownPeople

    data class Loaded(val balances: List<DirectedPersonBalance>) : KnownPeople
}

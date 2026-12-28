package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate

sealed interface PersonBalanceStatus {

    data class Open(val remaining: Money, val since: LocalDate) : PersonBalanceStatus

    data class Settled(val lastPaidOn: LocalDate?) : PersonBalanceStatus
}

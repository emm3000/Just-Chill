package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanDirection
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

@Serializable
data class TakenBackLoan(
    val loanId: String,
    val direction: LoanDirection,
    val personName: String,
    val cents: Long,
    val interestBps: Int,
    val lentAt: LocalDateTime,
    val note: String,
)

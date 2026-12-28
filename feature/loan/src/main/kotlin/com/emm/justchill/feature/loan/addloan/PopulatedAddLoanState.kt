package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.presentation.amount.TypedAmount
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

private val PreviewToday: LocalDate = LocalDate(2026, Month.DECEMBER, 28)

internal fun populatedAddLoanState(): AddLoanUiState = AddLoanUiState(
    today = PreviewToday,
    typed = TypedAmount("50"),
    knownPeople = KnownPeople.Loaded(
        listOf("Ana Torres", "Luis", "Juan", "Rosa").map { name: String ->
            DirectedPersonBalance(
                personKey = personKey(name),
                personName = name,
                direction = LoanDirection.Lent,
                status = PersonBalanceStatus.Settled(lastPaidOn = null),
            )
        },
    ),
)

package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.feature.loan.TypedInterest
import kotlinx.datetime.LocalDate

data class LoanEdits(
    val amount: Money? = null,
    val personName: String? = null,
    val date: LocalDate? = null,
    val note: String? = null,
    val interest: TypedInterest? = null,
)

internal fun LoanEdits.apartFrom(stored: Loan): LoanEdits = LoanEdits(
    amount = amount.takeUnless { it == stored.principal },
    personName = personName.takeUnless { it == stored.personName },
    date = date.takeUnless { it == stored.lentAt.date },
    note = note.takeUnless { it == stored.note },
    interest = interest.takeUnless { it?.bps == stored.interestBps }?.copy(isLastEditRefused = false),
)

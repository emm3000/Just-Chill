package com.emm.justchill.feature.loan.personchooser

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.Money

internal sealed interface PersonChipPress {

    data class Save(val direction: LoanDirection, val amount: Money) : PersonChipPress

    data class Choose(val chosen: String) : PersonChipPress
}

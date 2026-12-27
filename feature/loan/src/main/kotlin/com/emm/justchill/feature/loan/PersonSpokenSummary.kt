package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.loan.PersonBalanceUi

internal val PersonBalanceUi.spokenSummary: String
    get() = if (isSettled) "$personName, liquidado, $remaining" else "$personName, te debe $remaining"

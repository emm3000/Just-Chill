package com.emm.justchill.core.domain.limit

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth

data class MonthlyLimit(val month: YearMonth, val amount: Money?)

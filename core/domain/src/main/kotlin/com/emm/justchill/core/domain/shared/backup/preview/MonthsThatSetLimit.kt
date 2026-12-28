package com.emm.justchill.core.domain.shared.backup.preview

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot

internal fun LocalSnapshot.monthsThatSetLimit(): Set<YearMonth> =
    monthlyLimits.orEmpty().filter { it.amount != null }.mapTo(mutableSetOf()) { it.month }

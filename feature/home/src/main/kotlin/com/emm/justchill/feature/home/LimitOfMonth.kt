package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money

internal data class LimitOfMonth(val amount: Money?, val canBeOffered: Boolean)

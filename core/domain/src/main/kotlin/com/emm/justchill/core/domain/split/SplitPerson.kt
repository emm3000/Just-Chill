package com.emm.justchill.core.domain.split

import com.emm.justchill.core.domain.shared.Money

data class SplitPerson(val name: String, val customShare: Money? = null)

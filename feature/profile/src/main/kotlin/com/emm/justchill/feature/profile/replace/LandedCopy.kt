package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.domain.shared.backup.CopyOrigin
import kotlinx.datetime.LocalDate

data class LandedCopy(
    val copyDay: LocalDate,
    val today: LocalDate,
    val movements: Int,
    val debts: Int,
    val origin: CopyOrigin,
)

package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.domain.shared.backup.CopySource
import kotlinx.datetime.LocalDate

data class LandedCopy(
    val copyDay: LocalDate,
    val today: LocalDate,
    val movements: Int,
    val debts: Int,
    val source: CopySource,
)

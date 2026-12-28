package com.emm.justchill.feature.profile.replace

import kotlinx.datetime.LocalDate

data class LandedCopy(val copyDay: LocalDate, val today: LocalDate, val movements: Int, val debts: Int)

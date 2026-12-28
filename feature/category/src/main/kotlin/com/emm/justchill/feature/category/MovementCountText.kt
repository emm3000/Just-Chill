package com.emm.justchill.feature.category

import com.emm.justchill.core.presentation.format.NumberFormatEs

internal fun movementCountText(count: Int): String = when (count) {
    0 -> "Sin movimientos"
    1 -> "1 movimiento"
    else -> "${NumberFormatEs.integer(count.toLong())} movimientos"
}

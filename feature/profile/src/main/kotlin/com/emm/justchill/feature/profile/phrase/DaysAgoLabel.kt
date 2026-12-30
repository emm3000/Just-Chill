package com.emm.justchill.feature.profile.phrase

internal fun daysAgoLabel(days: Int): String = when (days) {
    0 -> "hoy"
    1 -> "ayer"
    else -> "hace $days días"
}

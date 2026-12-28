package com.emm.justchill.feature.profile

import com.emm.justchill.core.presentation.theme.ThemeChoice

internal fun ThemeChoice.label(): String = when (this) {
    ThemeChoice.Dark -> "Oscuro"
    ThemeChoice.Light -> "Claro"
    ThemeChoice.Phone -> "Como el teléfono"
}

internal fun ThemeChoice.explanation(): String = when (this) {
    ThemeChoice.Dark -> "Así viene JustChill"
    ThemeChoice.Light -> "Para leer bajo el sol"
    ThemeChoice.Phone -> "Cambia cuando cambia tu teléfono"
}

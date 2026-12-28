package com.emm.justchill.core.presentation.theme

enum class ThemeChoice {
    Dark,
    Light,
    Phone,
    ;

    fun isDark(isPhoneDark: Boolean): Boolean = when (this) {
        Dark -> true
        Light -> false
        Phone -> isPhoneDark
    }
}

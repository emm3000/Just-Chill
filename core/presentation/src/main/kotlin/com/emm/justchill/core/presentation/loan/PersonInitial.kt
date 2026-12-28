package com.emm.justchill.core.presentation.loan

fun personInitial(name: String): String {
    val trimmed: String = name.trim()
    if (trimmed.isEmpty()) return ""

    return String(Character.toChars(trimmed.codePointAt(0))).uppercase()
}

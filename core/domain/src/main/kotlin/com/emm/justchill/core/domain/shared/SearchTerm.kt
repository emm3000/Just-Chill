package com.emm.justchill.core.domain.shared

private val ACCENT_MAP: Map<Char, Char> = mapOf(
    'á' to 'a',
    'é' to 'e',
    'í' to 'i',
    'ó' to 'o',
    'ú' to 'u',
    'ü' to 'u',
    'ñ' to 'n',
)

class SearchTerm(typed: String) {

    private val folded: String = typed.trim().foldCaseAndAccents()

    fun isFoundIn(text: String): Boolean = folded in text.foldCaseAndAccents()
}

internal fun String.foldCaseAndAccents(): String =
    lowercase().map { letter: Char -> ACCENT_MAP[letter] ?: letter }.joinToString("")

package com.emm.justchill.core.domain.loan

private val WHITESPACE_RUN = Regex("\\s+")

private const val COMBINING_MARK_RANGE_START = '\u0300'
private const val COMBINING_MARK_RANGE_END = '\u036F'

private const val READER_KEY: String = "tu"

private val ACCENT_FOLD_MAP: Map<Char, Char> = mapOf(
    'á' to 'a', 'à' to 'a', 'â' to 'a', 'ä' to 'a', 'ã' to 'a',
    'é' to 'e', 'è' to 'e', 'ê' to 'e', 'ë' to 'e',
    'í' to 'i', 'ì' to 'i', 'î' to 'i', 'ï' to 'i',
    'ó' to 'o', 'ò' to 'o', 'ô' to 'o', 'ö' to 'o', 'õ' to 'o',
    'ú' to 'u', 'ù' to 'u', 'û' to 'u', 'ü' to 'u',
    'ñ' to 'n',
    'ç' to 'c',
)

fun personKey(personName: String): String {
    val lowercased = personName.lowercase()
    val folded = buildString {
        for (char in lowercased) append(ACCENT_FOLD_MAP[char] ?: char)
    }
    val withoutCombiningMarks = folded.filterNot { it in COMBINING_MARK_RANGE_START..COMBINING_MARK_RANGE_END }
    return withoutCombiningMarks.replace(WHITESPACE_RUN, " ").trim()
}

fun namesTheReader(personName: String): Boolean = personKey(personName) == READER_KEY

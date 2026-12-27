package com.emm.justchill.feature.profile

private const val LONGEST_WHOLE_NAME: Int = 48
private const val KEPT_START: Int = 27
private const val KEPT_END: Int = 20

private const val JOINER: Char = '\u200D'

private val invisibleMarks: Regex = Regex("(?!$JOINER)\\p{Cf}")
private val blanksAndLineBreaks: Regex = Regex("[\\p{Cc}\\p{Z}]+")
private val visibleCharacter: Regex = Regex("\\X")

internal fun importReplacementText(fileName: String?): String {
    val name: String = fileName.orEmpty().onOneLine().substringAfterLast('/')
        .trim { char -> char.isWhitespace() || char == JOINER }
    return "Esto va a borrar todo lo que tengas hoy y poner lo ${sourceText(name)}."
}

private fun String.onOneLine(): String = replace(invisibleMarks, "").replace(blanksAndLineBreaks, " ")

private fun sourceText(name: String): String =
    if (name.isEmpty()) "del archivo que elegiste, que llegó sin nombre" else "de «${shortened(name)}»"

private fun shortened(name: String): String {
    val characters: List<String> = visibleCharacter.findAll(name).map(MatchResult::value).toList()
    if (characters.size <= LONGEST_WHOLE_NAME) return name
    val start: String = characters.take(KEPT_START).joinToString("")
    val end: String = characters.takeLast(KEPT_END).joinToString("")
    return "$start…$end"
}

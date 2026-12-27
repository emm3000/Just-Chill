package com.emm.justchill.feature.profile

private const val LONGEST_WHOLE_NAME: Int = 48
private const val KEPT_START: Int = 27
private const val KEPT_END: Int = 20

private val invisibleMarks: Regex = Regex("\\p{Cf}+")
private val blanksAndLineBreaks: Regex = Regex("[\\p{Cc}\\p{Z}]+")

internal fun importReplacementText(fileName: String?): String {
    val name: String = fileName.orEmpty().onOneLine().substringAfterLast('/').trim()
    return "Esto va a borrar todo lo que tengas hoy y poner lo ${sourceText(name)}."
}

private fun String.onOneLine(): String = replace(invisibleMarks, "").replace(blanksAndLineBreaks, " ")

private fun sourceText(name: String): String =
    if (name.isEmpty()) "del archivo que elegiste, que llegó sin nombre" else "de «${shortened(name)}»"

private fun shortened(name: String): String {
    val length: Int = name.codePointCount(0, name.length)
    if (length <= LONGEST_WHOLE_NAME) return name
    val start: String = name.substring(0, name.offsetByCodePoints(0, KEPT_START))
    val end: String = name.substring(name.offsetByCodePoints(name.length, -KEPT_END))
    return "$start…$end"
}

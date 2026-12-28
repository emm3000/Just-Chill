package com.emm.justchill.feature.profile.phrase

private const val NAMES_WRITTEN_IN_FULL: Int = 3
private const val NAMES_BEFORE_THE_REST: Int = 2

private val soundsLikeY: Regex = Regex("^(h?[ií])(?!e).*", RegexOption.IGNORE_CASE)

internal fun accountNamesLine(names: List<String>): String = when {
    names.isEmpty() -> "Todavía no tienes ninguna"

    names.size == 1 -> names.single()

    names.size <= NAMES_WRITTEN_IN_FULL ->
        "${names.dropLast(1).joinToString(", ")} ${conjunctionBefore(names.last())} ${names.last()}"

    else -> "${names.take(NAMES_BEFORE_THE_REST).joinToString(", ")} y ${names.size - NAMES_BEFORE_THE_REST} más"
}

private fun conjunctionBefore(name: String): String = if (soundsLikeY.matches(name)) "e" else "y"

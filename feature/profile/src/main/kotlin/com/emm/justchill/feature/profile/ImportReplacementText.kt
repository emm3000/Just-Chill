package com.emm.justchill.feature.profile

private const val LONGEST_WHOLE_NAME: Int = 48
private const val KEPT_START: Int = 27
private const val KEPT_END: Int = 20

internal fun importReplacementText(fileName: String): String {
    val name: String = fileName.substringAfterLast('/').trim()
    val source: String = if (name.isEmpty()) {
        "del archivo que elegiste, que llegó sin nombre"
    } else {
        "de «${shortened(
            name,
        )}»"
    }
    return "Esto va a borrar todo lo que tengas hoy y poner lo $source."
}

private fun shortened(name: String): String =
    if (name.length <= LONGEST_WHOLE_NAME) name else "${name.take(KEPT_START)}…${name.takeLast(KEPT_END)}"

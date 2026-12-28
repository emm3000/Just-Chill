package com.emm.justchill.core.presentation.category

val selectableColorIds: List<String> =
    listOf("red", "orange", "yellow", "green", "teal", "blue", "purple", "pink", "brown", "gray")

fun colorLabel(colorId: String): String = when (colorId) {
    "red" -> "Rojo"
    "orange" -> "Naranja"
    "yellow" -> "Amarillo"
    "green" -> "Verde"
    "teal" -> "Turquesa"
    "blue" -> "Azul"
    "purple" -> "Morado"
    "pink" -> "Rosado"
    "brown" -> "Marrón"
    "gray" -> "Gris"
    else -> colorId
}

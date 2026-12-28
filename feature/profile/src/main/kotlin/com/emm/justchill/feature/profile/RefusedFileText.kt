package com.emm.justchill.feature.profile

private const val NOTHING_CHANGED: String = "Lo que tienes en este teléfono no cambió."

internal fun RefusedFile.title(): String = when (this) {
    RefusedFile.Damaged -> "Esa copia está dañada"
    RefusedFile.Empty -> "Ese archivo está vacío"
    RefusedFile.NotACopy -> "Ese archivo no es una copia de JustChill"
    RefusedFile.FromANewerApp -> "Esa copia es de una versión más nueva"
    RefusedFile.TooLarge -> "Ese archivo es demasiado grande"
    RefusedFile.Unreadable -> "No pudimos leer ese archivo"
}

internal fun RefusedFile.explanation(): String = when (this) {
    RefusedFile.Damaged -> "Prueba con otra que hayas guardado. $NOTHING_CHANGED"

    RefusedFile.Empty,
    RefusedFile.NotACopy,
    -> "Busca uno que empiece con «justchill-backup». $NOTHING_CHANGED"

    RefusedFile.FromANewerApp -> "Actualiza JustChill y vuelve a traerla. $NOTHING_CHANGED"

    RefusedFile.TooLarge -> "Este teléfono no puede abrirlo. $NOTHING_CHANGED"

    RefusedFile.Unreadable -> "Si está en la nube, revisa tu internet y vuelve a elegirlo. $NOTHING_CHANGED"
}

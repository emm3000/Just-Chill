package com.emm.justchill.feature.loan

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote

internal const val EMPTY_NOTE: String = "Nota"

internal fun noteOption(note: String, onClick: () -> Unit): PadOption {
    val hasNote: Boolean = note.isNotBlank()
    return PadOption(
        label = if (hasNote) note else EMPTY_NOTE,
        spokenLabel = if (hasNote) "Nota: $note" else "Agregar una nota",
        spokenAction = if (hasNote) "Cambiar la nota" else null,
        icon = Icons.Rounded.EditNote,
        onClick = onClick,
        isNote = true,
    )
}

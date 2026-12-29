package com.emm.justchill.feature.profile.privacy

internal data class PrivacyNote(val title: String, val text: String)

private val withAnIdentity = PrivacyNote(
    title = "Si entras con tu cuenta",
    text = "Guardamos tu correo. Con tu permiso, también subimos una copia de todo lo que hay en este teléfono. " +
        "Si eliminas tu cuenta, borramos las dos cosas.",
)

internal fun privacyNotes(isCloudBackupAvailable: Boolean): List<PrivacyNote> = listOfNotNull(
    PrivacyNote(
        title = "Tu plata vive en tu teléfono",
        text = "Lo que anotas se guarda aquí. ${if (isCloudBackupAvailable) "Sin cuenta, solo" else "Solo"} " +
            "sale de este teléfono si tú lo guardas en un archivo o lo compartes.",
    ),
    withAnIdentity.takeIf { isCloudBackupAvailable },
    PrivacyNote(
        title = "No miramos ni vendemos",
        text = "No hay anuncios ni seguimiento. Si algo falla, la versión de Play Store nos manda el tipo de " +
            "error y en qué parte de la app ocurrió, nunca lo que anotaste.",
    ),
    PrivacyNote(
        title = "Los archivos son tuyos",
        text = "Cuando guardas una copia en un archivo, tú decides dónde queda y a quién se la das.",
    ),
    PrivacyNote(
        title = "Si cambias de teléfono",
        text = if (isCloudBackupAvailable) {
            "Entra con tu cuenta en el nuevo y trae tu última copia, o guarda antes una en un archivo. " +
                "Sin ninguna no podemos recuperar lo que anotaste."
        } else {
            "Guarda antes una copia en un archivo. Sin ella no podemos recuperar lo que anotaste."
        },
    ),
)

package com.emm.justchill.feature.profile.privacy

internal data class PrivacyNote(val title: String, val text: String)

private val withAnIdentity = PrivacyNote(
    title = "Si entras con tu cuenta",
    text = "Guardamos tu correo. Con tu permiso, también subimos una copia de todo lo que hay en este teléfono. " +
        "Si eliminas tu cuenta, borramos las dos cosas.",
)

private const val ANDROID_COPY_IS_NOT_ENOUGH: String =
    "Al configurar el teléfono nuevo, Android puede ofrecerte su copia, pero a esa le puede faltar lo último."

internal fun privacyNotes(isCloudBackupAvailable: Boolean): List<PrivacyNote> = listOfNotNull(
    PrivacyNote(
        title = "Tu plata vive en tu teléfono",
        text = "Lo que anotas se guarda aquí. ${if (isCloudBackupAvailable) "Sin cuenta, nosotros" else "Nosotros"} " +
            "no lo recibimos.",
    ),
    PrivacyNote(
        title = "La copia de Android",
        text = "Si tienes activada la copia de seguridad de tu teléfono y un bloqueo de pantalla, Android puede " +
            "guardar en Google una copia cifrada de lo que anotas. Nosotros no la vemos.",
    ),
    withAnIdentity.takeIf { isCloudBackupAvailable },
    PrivacyNote(
        title = "No miramos ni vendemos",
        text = "No hay anuncios ni seguimiento. La versión de Play Store manda a Google datos básicos cada vez " +
            "que la abres, como el modelo de tu teléfono. Si algo falla, manda también el tipo de error y en qué " +
            "parte de la app ocurrió, nunca lo que anotaste.",
    ),
    PrivacyNote(
        title = "Los archivos son tuyos",
        text = "Cuando guardas una copia en un archivo, tú decides dónde queda y a quién se la das.",
    ),
    PrivacyNote(
        title = "Si cambias de teléfono",
        text = if (isCloudBackupAvailable) {
            "Entra con tu cuenta en el nuevo y trae tu última copia, o guarda antes una en un archivo. " +
                "Sin ninguna no podemos recuperar lo que anotaste. $ANDROID_COPY_IS_NOT_ENOUGH"
        } else {
            "Guarda antes una copia en un archivo. Sin ella no podemos recuperar lo que anotaste. " +
                ANDROID_COPY_IS_NOT_ENOUGH
        },
    ),
)

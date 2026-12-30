package com.emm.justchill.feature.profile.privacy

internal data class PrivacyNote(val title: String, val text: String)

internal val privacyNotes: List<PrivacyNote> = listOf(
    PrivacyNote(
        title = "Tu plata vive en tu teléfono",
        text = "Lo que anotas se guarda aquí. Nosotros no lo recibimos.",
    ),
    PrivacyNote(
        title = "La copia de Android",
        text = "Si tienes activada la copia de seguridad de tu teléfono y un bloqueo de pantalla, Android puede " +
            "guardar en Google una copia cifrada de lo que anotas. Nosotros no la vemos.",
    ),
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
        text = "Guarda antes una copia en un archivo. Sin ella no podemos recuperar lo que anotaste. Al configurar " +
            "el teléfono nuevo, Android puede ofrecerte su copia, pero a esa le puede faltar lo último.",
    ),
)

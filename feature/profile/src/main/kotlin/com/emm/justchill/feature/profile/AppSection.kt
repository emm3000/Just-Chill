package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.Composable
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.SectionTitle

@Composable
internal fun AppSection(theme: ThemeChoice, onThemeClick: () -> Unit, onPrivacyClick: () -> Unit) {
    Column {
        SectionTitle(title = "La app")
        SettingsRow(
            icon = Icons.Rounded.Contrast,
            title = "Tema",
            secondLine = theme.label(),
            action = LabeledAction(label = "Cambiar el tema", onClick = onThemeClick),
        )
        SettingsRow(
            icon = Icons.Rounded.Lock,
            title = "Privacidad",
            secondLine = "Tu plata vive en tu teléfono",
            action = LabeledAction(label = "Leer cómo cuidamos tus datos", onClick = onPrivacyClick),
        )
    }
}

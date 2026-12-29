package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.feature.profile.identity.identityLabel
import com.emm.justchill.feature.profile.identity.identityPurposeLine

@Composable
internal fun IdentitySection(state: ProfileUiState, onIdentityClick: () -> Unit) {
    Column {
        SectionTitle(title = "Tu cuenta")
        SettingsRow(
            icon = Icons.Rounded.Mail,
            title = state.session.identityLabel,
            secondLine = identityPurposeLine(state.isCloudBackupAvailable),
            action = LabeledAction(label = "Cerrar sesión o eliminar tu cuenta", onClick = onIdentityClick),
        )
    }
}

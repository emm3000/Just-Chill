package com.emm.justchill.feature.profile

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.runtime.Composable

@Composable
internal fun AppSection(appVersion: String, privacyMeta: String, onAboutClick: () -> Unit, onPrivacyClick: () -> Unit) {
    ProfileSection(title = "App") {
        ProfileRow(
            icon = Icons.Outlined.Info,
            label = "Acerca de JustChill",
            meta = "El manifiesto · v$appVersion",
            isNavigable = true,
            onClick = onAboutClick,
        )
        ProfileRow(
            icon = Icons.Outlined.Shield,
            label = "Privacidad",
            meta = privacyMeta,
            isNavigable = true,
            onClick = onPrivacyClick,
        )
    }
}

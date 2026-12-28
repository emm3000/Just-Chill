package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.atoms.QuietButtonTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme

private val whatEachActionTouches: List<String> = listOf(
    "Si cierras sesión, tus datos siguen en este teléfono.",
    "Si eliminas tu cuenta, también se borran tus copias de la nube.",
)

@Composable
internal fun IdentitySheet(
    email: String,
    onSignOutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    ProfileSheet(title = email, paragraphs = whatEachActionTouches, onDismiss = onDismiss) {
        NeutralButton(label = "Cerrar sesión", onClick = onSignOutClick)
        QuietButton(
            label = "Eliminar cuenta",
            onClick = onDeleteAccountClick,
            tone = QuietButtonTone.Danger,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@PreviewAtom
@Composable
private fun IdentitySheetPreview() {
    EmmTheme {
        IdentitySheet(email = "qa@example.com", onSignOutClick = {}, onDeleteAccountClick = {}, onDismiss = {})
    }
}

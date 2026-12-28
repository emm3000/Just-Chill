package com.emm.justchill.feature.profile.cloud

import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.AskSheet
import com.emm.justchill.core.ui.atoms.AskSheetTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.profile.identity.SessionUiState

internal const val CONSENT_ACTION: String = "Entendido, hacer la copia"

@Composable
internal fun CloudCopyConsentSheet(session: SessionUiState, onGive: () -> Unit, onPostpone: () -> Unit) {
    AskSheet(
        title = "Tu copia va a llevar todo",
        text = consentText(session),
        confirmLabel = CONSENT_ACTION,
        onConfirm = onGive,
        dismissLabel = "Ahora no",
        onDismiss = onPostpone,
        tone = AskSheetTone.Main,
    )
}

internal fun consentText(session: SessionUiState): String {
    val destination: String = (session as? SessionUiState.SignedIn)?.email ?: "tu cuenta"
    return "Todo lo que hay en este teléfono se copia a $destination, también lo que anotaste con otra cuenta. " +
        "Cerrar sesión no borra nada de aquí."
}

@PreviewAtom
@Composable
private fun CloudCopyConsentSheetPreview() {
    EmmTheme {
        CloudCopyConsentSheet(session = SessionUiState.SignedIn("ana@example.com"), onGive = {}, onPostpone = {})
    }
}

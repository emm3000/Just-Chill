package com.emm.justchill.feature.account

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import com.emm.justchill.core.ui.atoms.Callout
import com.emm.justchill.core.ui.atoms.CalloutTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun UnreadAccountsCallout(unread: String) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Callout(
        icon = Icons.Outlined.ErrorOutline,
        text = AnnotatedString(unreadSentence(unread)),
        tone = CalloutTone.Slate,
        modifier = Modifier.padding(start = spacing.s4, end = spacing.s4, top = spacing.s4),
    )
}

internal fun unreadSentence(unread: String): String =
    "No pudimos leer $unread: cambia de pestaña y vuelve para intentarlo de nuevo."

@PreviewAtom
@Composable
private fun UnreadAccountsCalloutPreview() {
    EmmTheme { UnreadAccountsCallout(unread = "tus cuentas ni tus préstamos") }
}

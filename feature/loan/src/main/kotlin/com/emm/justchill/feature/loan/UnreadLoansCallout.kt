package com.emm.justchill.feature.loan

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
internal fun UnreadLoansCallout(unread: String) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Callout(
        icon = Icons.Outlined.ErrorOutline,
        text = AnnotatedString("No pudimos leer $unread: regresa y entra otra vez."),
        tone = CalloutTone.Information,
        modifier = Modifier.padding(start = spacing.s4, end = spacing.s4, top = spacing.s4),
    )
}

@PreviewAtom
@Composable
private fun UnreadLoansCalloutPreview() {
    EmmTheme { UnreadLoansCallout(unread = "tus préstamos") }
}

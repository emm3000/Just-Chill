package com.emm.justchill.feature.transaction.list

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

internal const val UNREAD_MONTH: String =
    "No pudimos leer este mes: cambia de mes o de pestaña y vuelve para intentarlo de nuevo."
internal const val UNREAD_RESULTS: String =
    "No pudimos leer tus movimientos: cambia de pestaña y vuelve para intentarlo de nuevo."
internal const val UNREAD_CATEGORIES: String =
    "No pudimos leer tus categorías: cambia de pestaña y vuelve para intentarlo de nuevo."

@Composable
internal fun UnreadCallout(sentence: String) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Callout(
        icon = Icons.Outlined.ErrorOutline,
        text = AnnotatedString(sentence),
        tone = CalloutTone.Information,
        modifier = Modifier.padding(start = spacing.s4, end = spacing.s4, top = spacing.s4),
    )
}

@PreviewAtom
@Composable
private fun UnreadCalloutPreview() {
    EmmTheme { UnreadCallout(sentence = UNREAD_MONTH) }
}

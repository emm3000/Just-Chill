package com.emm.justchill.feature.category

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
internal fun UnreadCategoriesCallout() {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Callout(
        icon = Icons.Outlined.ErrorOutline,
        text = AnnotatedString("No pudimos leer tus categorías: regresa y entra otra vez."),
        tone = CalloutTone.Information,
        modifier = Modifier.padding(start = spacing.s5, end = spacing.s5, top = spacing.s4),
    )
}

@PreviewAtom
@Composable
private fun UnreadCategoriesCalloutPreview() {
    EmmTheme { UnreadCategoriesCallout() }
}

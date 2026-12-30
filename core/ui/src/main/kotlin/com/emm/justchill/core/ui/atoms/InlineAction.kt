package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun InlineAction(action: LabeledAction, modifier: Modifier = Modifier) {
    QuietButton(
        label = action.label,
        onClick = action.onClick,
        isUnderlined = true,
        modifier = modifier.offset(x = -LocalEmmSpacing.current.s4),
    )
}

@PreviewAtom
@Composable
private fun InlineActionPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            InlineAction(action = LabeledAction(label = "Traer una copia", onClick = {}))
        }
    }
}

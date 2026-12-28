package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun InlineAction(action: LabeledAction, modifier: Modifier = Modifier, isBusy: Boolean = false) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.offset(x = -spacing.s4)) {
        QuietButton(
            label = action.label,
            onClick = action.onClick,
            isEnabled = !isBusy,
            isUnderlined = true,
            modifier = Modifier
                .weight(1f, fill = false)
                .semantics { if (isBusy) stateDescription = BUSY_STATE },
        )
        if (isBusy) BusyRing(ink = LocalEmmColors.current.textSecondary, modifier = Modifier.offset(x = -spacing.s2))
    }
}

@PreviewAtom
@Composable
private fun InlineActionPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            InlineAction(action = LabeledAction(label = "Traer una copia", onClick = {}))
            InlineAction(action = LabeledAction(label = "Enviar otra vez", onClick = {}), isBusy = true)
        }
    }
}

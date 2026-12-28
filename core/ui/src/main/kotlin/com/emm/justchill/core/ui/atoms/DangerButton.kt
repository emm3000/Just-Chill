package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun DangerButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: ButtonState = ButtonState.Enabled,
) {
    val colors: EmmColors = LocalEmmColors.current

    PillButton(
        label = label,
        onClick = onClick,
        ground = colors.danger,
        ink = colors.bg,
        state = state,
        modifier = modifier,
    )
}

@PreviewAtom
@Composable
private fun DangerButtonPreview() {
    EmmTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2),
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5),
        ) {
            DangerButton(label = "Borrar categoría", onClick = {})
            DangerButton(label = "Borrar categoría", onClick = {}, state = ButtonState.Disabled)
            DangerButton(label = "Borrar categoría", onClick = {}, state = ButtonState.Busy)
        }
    }
}

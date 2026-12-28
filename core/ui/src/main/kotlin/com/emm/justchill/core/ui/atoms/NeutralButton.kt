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
fun NeutralButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: ButtonState = ButtonState.Enabled,
) {
    val colors: EmmColors = LocalEmmColors.current

    PillButton(
        label = label,
        onClick = onClick,
        ground = colors.surface2,
        ink = colors.textPrimary,
        state = state,
        modifier = modifier,
    )
}

@PreviewAtom
@Composable
private fun NeutralButtonPreview() {
    EmmTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2),
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5),
        ) {
            NeutralButton(label = "Me pagó", onClick = {})
            NeutralButton(label = "Me pagó", onClick = {}, state = ButtonState.Disabled)
            NeutralButton(label = "Me pagó", onClick = {}, state = ButtonState.Busy)
        }
    }
}

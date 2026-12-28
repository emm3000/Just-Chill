package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun MainButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ground: MainButtonGround = MainButtonGround.Accent,
    state: ButtonState = ButtonState.Enabled,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors: EmmColors = LocalEmmColors.current
    val groundColor: Color = when (ground) {
        MainButtonGround.Accent -> colors.accent
        MainButtonGround.TextPrimary -> colors.textPrimary
    }
    val ink: Color = when (ground) {
        MainButtonGround.Accent -> colors.onAccent
        MainButtonGround.TextPrimary -> colors.bg
    }

    PillButton(
        label = label,
        onClick = onClick,
        ground = groundColor,
        ink = ink,
        state = state,
        modifier = modifier,
        leading = leading,
    )
}

@PreviewAtom
@Composable
private fun MainButtonPreview() {
    EmmTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2),
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5),
        ) {
            MainButton(label = "Guardar cambios", onClick = {})
            MainButton(label = "Guardar cambios", onClick = {}, state = ButtonState.Disabled)
            MainButton(label = "Guardar cambios", onClick = {}, state = ButtonState.Busy)
            MainButton(label = "Listo", onClick = {}, ground = MainButtonGround.TextPrimary)
        }
    }
}

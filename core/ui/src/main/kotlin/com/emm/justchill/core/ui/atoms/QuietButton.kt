package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val QuietButtonHeight: Dp = 52.dp

private val QuietButtonCorner: Dp = QuietButtonHeight / 2

@Composable
fun QuietButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: QuietButtonTone = QuietButtonTone.Neutral,
    isEnabled: Boolean = true,
    isUnderlined: Boolean = false,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()
    val enabledInk: Color = when (tone) {
        QuietButtonTone.Neutral -> colors.textPrimary
        QuietButtonTone.Danger -> colors.danger
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = QuietButtonHeight)
            .widthIn(min = spacing.s12)
            .pillFocusRing(isFocused = isFocused, color = colors.accentInk, corner = QuietButtonCorner)
            .clip(RoundedCornerShape(QuietButtonCorner))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = enabledInk),
                enabled = isEnabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = spacing.s4, vertical = spacing.s1),
    ) {
        Text(
            text = label,
            style = LocalEmmType.current.titleM,
            color = if (isEnabled) enabledInk else colors.textSecondary,
            textAlign = TextAlign.Center,
            textDecoration = if (isUnderlined) TextDecoration.Underline else null,
        )
    }
}

@PreviewAtom
@Composable
private fun QuietButtonPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            QuietButton(label = "Ahora no", onClick = {})
            QuietButton(label = "Borrar categoría", onClick = {}, tone = QuietButtonTone.Danger)
            QuietButton(label = "Cancelar", onClick = {}, isEnabled = false)
            QuietButton(label = "Enviar otra vez", onClick = {}, isUnderlined = true)
        }
    }
}

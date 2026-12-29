package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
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

private val NoticeHeight: Dp = 56.dp

@Composable
fun Notice(message: String, modifier: Modifier = Modifier, action: LabeledAction? = null) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Layout(
        content = {
            Text(
                text = message,
                style = LocalEmmType.current.labelL,
                color = colors.bg,
                modifier = Modifier.padding(vertical = spacing.s2),
            )
            if (action != null) NoticeAction(action)
        },
        measurePolicy = TextBesideEndPolicy(gap = spacing.s0, canEndShrink = true),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = NoticeHeight)
            .background(color = colors.textPrimary, shape = RoundedCornerShape(NoticeHeight / 2))
            .padding(start = spacing.s5, end = if (action == null) spacing.s5 else spacing.s2)
            .padding(vertical = spacing.s1),
    )
}

@Composable
private fun NoticeAction(action: LabeledAction) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .heightIn(min = spacing.s12)
            .widthIn(min = spacing.s12)
            .pillFocusRing(isFocused = isFocused, color = colors.bg, corner = spacing.s6)
            .clip(RoundedCornerShape(spacing.s6))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.bg),
                role = Role.Button,
                onClick = action.onClick,
            )
            .padding(horizontal = spacing.s3),
    ) {
        Text(
            text = action.label,
            style = LocalEmmType.current.labelL,
            color = colors.bg,
            textDecoration = TextDecoration.Underline,
        )
    }
}

@PreviewAtom
@Composable
private fun NoticePreview() {
    EmmTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2),
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s3),
        ) {
            Notice(
                message = "Guardaste S/\u00A018.00 en Comida",
                action = LabeledAction(label = "Deshacer", onClick = {}),
            )
            Notice(message = "Guardamos tu copia")
        }
    }
}

package com.emm.justchill.core.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.emm.justchill.core.ui.atoms.ChevronTrailing
import com.emm.justchill.core.ui.atoms.FocusRingStroke
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun EditedAmount(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    EditedAmount(onClick = onClick, modifier = modifier) { inTheRow: Modifier ->
        AmountFigure(text = text, ink = LocalEmmColors.current.textPrimary, modifier = inTheRow)
    }
}

@Composable
fun EditedAmount(onClick: () -> Unit, modifier: Modifier = Modifier, figure: @Composable (Modifier) -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isPressed: Boolean by interactionSource.collectIsPressedAsState()
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = modifier
            .fillMaxWidth()
            .background(if (isPressed) colors.surface1 else Color.Transparent)
            .border(
                width = FocusRingStroke,
                color = if (isFocused) colors.accentInk else Color.Transparent,
                shape = LocalEmmRadii.current.rBlock,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = "Cambiar el monto",
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = spacing.s12)
            .padding(horizontal = spacing.s5, vertical = spacing.s2),
    ) {
        figure(Modifier.weight(1f))
        ChevronTrailing()
    }
}

@PreviewAtom
@Composable
private fun EditedAmountPreview() {
    EmmTheme { EditedAmount(text = "S/\u00A018.00", onClick = {}) }
}

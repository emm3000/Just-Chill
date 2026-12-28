package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun <T> TwoWayControl(
    first: T,
    second: T,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val shapeOfOneOrTwoLines: Shape = RoundedCornerShape(spacing.s6)

    Layout(
        content = {
            listOf(first, second).forEach { option: T ->
                Half(label = label(option), isSelected = option == selected, onClick = { onSelect(option) })
            }
        },
        measurePolicy = PairMeasurePolicy(gap = spacing.s0, isAlwaysFilling = false),
        modifier = modifier
            .background(color = LocalEmmColors.current.surface1, shape = shapeOfOneOrTwoLines)
            .selectableGroup(),
    )
}

@Composable
private fun Half(label: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()
    val ink: Color = if (isSelected) colors.bg else colors.textSecondary

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .heightIn(min = spacing.s12)
            .widthIn(min = spacing.s12)
            .pillFocusRing(isFocused = isFocused, color = colors.accentInk)
            .clip(LocalEmmRadii.current.rFull)
            .background(if (isSelected) colors.textPrimary else Color.Transparent)
            .selectable(
                selected = isSelected,
                interactionSource = interactionSource,
                indication = ripple(color = ink),
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = spacing.s5, vertical = spacing.s1),
    ) {
        Text(text = label, style = LocalEmmType.current.labelL, color = ink, textAlign = TextAlign.Center)
    }
}

@PreviewAtom
@Composable
private fun TwoWayControlPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            TwoWayControl(first = "Gasto", second = "Ingreso", selected = "Gasto", onSelect = {}, label = { it })
        }
    }
}

package com.emm.justchill.feature.category

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import com.emm.justchill.core.presentation.category.colorLabel
import com.emm.justchill.core.presentation.category.selectableColorIds
import com.emm.justchill.core.ui.atoms.CategoryTag
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

private const val COLORS_PER_LINE: Int = 2

@Composable
internal fun ColorGrid(selected: String, onSelect: (String) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.s2),
        modifier = Modifier.selectableGroup(),
    ) {
        selectableColorIds.chunked(COLORS_PER_LINE).forEach { line: List<String> ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.s2)) {
                line.forEach { colorId: String ->
                    ColorOption(
                        colorId = colorId,
                        isSelected = colorId == selected,
                        onClick = { onSelect(colorId) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorOption(colorId: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val shape: Shape = LocalEmmRadii.current.rS
    val ring: Color = if (isSelected) colors.borderFocus else colors.border

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .clip(shape)
            .border(spacing.hairline, ring, shape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = spacing.s12)
            .padding(horizontal = spacing.s2),
    ) {
        CategoryTag(
            name = colorLabel(colorId),
            hue = colors.resolvedHue(colorId),
            modifier = Modifier.weight(1f, fill = false),
        )
        if (isSelected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier
                    .padding(start = spacing.s1)
                    .size(spacing.s5),
            )
        }
    }
}

@PreviewAtom
@Composable
private fun ColorGridPreview() {
    EmmTheme {
        Box(
            modifier = Modifier
                .background(LocalEmmColors.current.bg)
                .padding(LocalEmmSpacing.current.s4),
        ) {
            ColorGrid(selected = "red", onSelect = {})
        }
    }
}

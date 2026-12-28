package com.emm.justchill.feature.category.form

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.presentation.category.CategoryIcon
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.TagHue

private const val MOST_ICONS_PER_LINE: Int = 6

@Composable
internal fun IconGrid(form: CategoryFormUi, onPick: (String) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.s5)) {
        val iconsPerLine: Int = iconsPerLine(width = maxWidth, target = spacing.s12, gap = spacing.s1)

        Column(verticalArrangement = Arrangement.spacedBy(spacing.s1), modifier = Modifier.selectableGroup()) {
            form.offeredIcons.chunked(iconsPerLine).forEach { line: List<CategoryIcon> ->
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.s1)) {
                    line.forEach { icon: CategoryIcon ->
                        IconOption(
                            icon = icon,
                            hue = LocalEmmColors.current.resolvedHue(form.colorId),
                            isSelected = icon.id == form.iconId,
                            onClick = { onPick(icon.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(iconsPerLine - line.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

private fun iconsPerLine(width: Dp, target: Dp, gap: Dp): Int =
    ((width + gap) / (target + gap)).toInt().coerceIn(1, MOST_ICONS_PER_LINE)

@Composable
private fun IconOption(
    icon: CategoryIcon,
    hue: TagHue,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val shape: Shape = LocalEmmRadii.current.rTile
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()
    val ring: Color = colors.pickedRing(isSelected = isSelected, isFocused = isFocused)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(if (isSelected) hue.ground else colors.surface1)
            .border(width = spacing.hairline * 2, color = ring, shape = shape)
            .selectable(
                selected = isSelected,
                interactionSource = interactionSource,
                indication = ripple(color = colors.textPrimary),
                role = Role.RadioButton,
                onClick = onClick,
            ),
    ) {
        Icon(
            imageVector = icon.icon,
            contentDescription = icon.label,
            tint = if (isSelected) hue.ink else colors.textPrimary,
            modifier = Modifier.size(spacing.s6),
        )
    }
}

@PreviewAtom
@Composable
private fun IconGridPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            IconGrid(
                form = CategoryFormUi(start = CategoryUpdate(name = "Mascotas", icon = "pets", color = "teal")),
                onPick = {},
            )
        }
    }
}

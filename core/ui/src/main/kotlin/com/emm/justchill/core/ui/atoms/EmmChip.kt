package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val SmallestLabel: TextUnit = 12.sp

private val ChipOutline: Dp = 2.dp

private val TwoLinesInset: Dp = 2.dp

private val WidestChip: Dp = 320.dp

@Composable
fun EmmChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: ChipTone = ChipTone.Filled,
    isSelected: Boolean? = null,
    isEnabled: Boolean = true,
    hasListArrow: Boolean = false,
    spokenLabel: String? = null,
    spokenAction: String? = null,
    maxLines: Int = 2,
    labelStyle: TextStyle = LocalEmmType.current.labelL,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val shape: Shape = RoundedCornerShape(spacing.s6)
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()
    val isChosen: Boolean = isSelected == true
    val ink: Color = colors.chipInk(tone, isChosen, isEnabled)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s2),
        modifier = modifier
            .heightIn(min = spacing.s12)
            .widthIn(min = spacing.s12, max = WidestChip)
            .pillFocusRing(isFocused = isFocused, color = colors.accentInk, corner = spacing.s6)
            .clip(shape)
            .background(colors.chipGround(tone, isChosen, isEnabled))
            .border(width = ChipOutline, color = colors.chipOutline(tone, isChosen), shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = ink),
                enabled = isEnabled,
                onClickLabel = spokenAction,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                if (isSelected != null) selected = isSelected
                if (spokenLabel != null) contentDescription = spokenLabel
            }
            .padding(
                start = if (leading == null) spacing.s4 else spacing.s3,
                end = if (hasListArrow) spacing.s3 else spacing.s4,
                top = TwoLinesInset,
                bottom = TwoLinesInset,
            ),
    ) {
        if (leading != null) CompositionLocalProvider(LocalContentColor provides ink, content = leading)
        ChipLabel(
            text = label,
            style = labelStyle,
            ink = ink,
            maxLines = maxLines,
            modifier = Modifier
                .weight(1f, fill = false)
                .semantics { if (spokenLabel != null) hideFromAccessibility() },
        )
        if (hasListArrow) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(spacing.s5),
            )
        }
    }
}

@Composable
private fun ChipLabel(text: String, style: TextStyle, ink: Color, maxLines: Int, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = style,
        color = ink,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        autoSize = if (maxLines == 1) null else WholeWordsAutoSize(smallest = SmallestLabel, largest = style.fontSize),
        modifier = modifier,
    )
}

private fun EmmColors.chipGround(tone: ChipTone, isChosen: Boolean, isEnabled: Boolean): Color = when {
    !isEnabled -> surface2
    isChosen -> textPrimary
    tone == ChipTone.Outlined -> Color.Transparent
    else -> surface1
}

private fun EmmColors.chipInk(tone: ChipTone, isChosen: Boolean, isEnabled: Boolean): Color = when {
    !isEnabled -> textSecondary
    isChosen -> bg
    tone == ChipTone.Muted -> textSecondary
    else -> textPrimary
}

private fun EmmColors.chipOutline(tone: ChipTone, isChosen: Boolean): Color =
    if (tone == ChipTone.Outlined && !isChosen) borderFocus else Color.Transparent

@PreviewAtom
@Composable
private fun EmmChipPreview() {
    EmmTheme {
        val spacing: EmmSpacing = LocalEmmSpacing.current
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.s2),
            verticalArrangement = Arrangement.spacedBy(spacing.s2),
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(spacing.s5),
        ) {
            EmmChip(label = "Hoy", onClick = {})
            EmmChip(label = "Comida", onClick = {}, tone = ChipTone.Muted)
            EmmChip(label = "Dic", onClick = {}, isSelected = true)
            EmmChip(label = "Nov", onClick = {}, isSelected = false)
            EmmChip(label = "Yape", onClick = {}, isEnabled = false)
            EmmChip(label = "Categoría", onClick = {}, hasListArrow = true)
            EmmChip(
                label = "Más",
                onClick = {},
                tone = ChipTone.Outlined,
                leading = { Icon(Icons.Rounded.Search, contentDescription = null) },
            )
        }
    }
}

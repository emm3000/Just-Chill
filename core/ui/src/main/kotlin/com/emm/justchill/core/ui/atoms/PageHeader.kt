package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.core.ui.theme.TagHue
import com.emm.justchill.core.ui.theme.edgeGiveback

private val PageGlyphSize: Dp = 28.dp

@Suppress("LongParameterList")
@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    hasCover: Boolean = false,
    icon: ImageVector? = null,
    iconHue: TagHue? = null,
    onTitleClick: (() -> Unit)? = null,
    onTitleClickLabel: String? = null,
    actionsArtwork: Dp = LocalEmmSpacing.current.s12,
    column: Dp = LocalEmmSpacing.current.s4,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val actionsEnd: Dp = if (actions != null) column - spacing.edgeGiveback(actionsArtwork) else column

    Column(modifier = modifier.fillMaxWidth()) {
        PageOpening(hasCover = hasCover, icon = icon, iconHue = iconHue, column = column)
        PageTitleLine(modifier = Modifier.padding(start = column, end = actionsEnd)) {
            PageTitle(title = title, onClick = onTitleClick, onClickLabel = onTitleClickLabel)
            if (actions != null) {
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
        }
    }
}

@Composable
private fun PageOpening(hasCover: Boolean, icon: ImageVector?, iconHue: TagHue?, column: Dp) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val tileModifier: Modifier = Modifier.padding(start = column, bottom = spacing.s1)

    if (hasCover && icon != null) {
        val tileOverlap: Dp = spacing.s12 / 2
        Box(contentAlignment = Alignment.BottomStart) {
            PageCover(modifier = Modifier.padding(bottom = tileOverlap + spacing.s1))
            PageTile(icon = icon, hue = iconHue, modifier = tileModifier)
        }
    } else if (hasCover) {
        PageCover()
    } else if (icon != null) {
        PageTile(icon = icon, hue = iconHue, modifier = tileModifier)
    }
}

@Composable
private fun PageTile(icon: ImageVector, hue: TagHue?, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val shape: Shape = LocalEmmRadii.current.rM
    val ground: Color = hue?.ground ?: colors.bg
    val edge: Color = hue?.ground ?: colors.border

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(spacing.s12)
            .background(ground, shape)
            .border(spacing.hairline, edge, shape),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = hue?.ink ?: colors.accent,
            modifier = Modifier.size(PageGlyphSize),
        )
    }
}

@Composable
private fun PageTitle(title: String, onClick: (() -> Unit)?, onClickLabel: String?) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val action: Modifier = if (onClick != null) {
        Modifier
            .clip(LocalEmmRadii.current.rS)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClickLabel = onClickLabel,
                role = Role.Button,
                onClick = onClick,
            )
    } else {
        Modifier
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s1),
        modifier = action
            .semantics(mergeDescendants = true) { heading() }
            .heightIn(min = spacing.s12)
            .padding(vertical = spacing.s1),
    ) {
        Text(
            text = title,
            style = LocalEmmType.current.headlineL,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (onClick != null) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(spacing.s5),
            )
        }
    }
}

@Composable
private fun PageTitleLine(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(
        content = content,
        modifier = modifier.fillMaxWidth(),
        measurePolicy = { measurables: List<Measurable>, constraints: Constraints ->
            measureTitleLine(measurables, constraints)
        },
    )
}

private fun MeasureScope.measureTitleLine(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
    val width: Int = constraints.maxWidth
    val title: Measurable = measurables.first()
    val loose: Constraints = constraints.copy(minWidth = 0, minHeight = 0)
    val actions: Placeable? = measurables.getOrNull(1)?.measure(loose)
    val actionsWidth: Int = actions?.width ?: 0
    val besideActions: Int = (width - actionsWidth).coerceAtLeast(0)
    val longestWord: Int = title.minIntrinsicWidth(Constraints.Infinity)
    val isStacked: Boolean = longestWord > besideActions
    val titleWidth: Int = if (isStacked) width else besideActions
    val titlePlaceable: Placeable = title.measure(loose.copy(maxWidth = titleWidth))
    val actionsHeight: Int = actions?.height ?: 0
    val height: Int = if (isStacked) {
        titlePlaceable.height + actionsHeight
    } else {
        maxOf(titlePlaceable.height, actionsHeight)
    }

    return layout(width, height) {
        titlePlaceable.placeRelative(0, 0)
        actions?.placeRelative(width - actionsWidth, if (isStacked) titlePlaceable.height else 0)
    }
}

@PreviewAtom
@Composable
private fun PageHeaderPreview() {
    EmmTheme {
        val colors: EmmColors = LocalEmmColors.current
        Column(
            verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s6),
            modifier = Modifier.background(colors.bg),
        ) {
            PageHeader(
                title = "Diciembre",
                hasCover = true,
                icon = Icons.Outlined.CalendarMonth,
                onTitleClick = {},
                onTitleClickLabel = "Cambiar de mes",
            ) {
                IconBtn(icon = Icons.Outlined.Search, onClick = {}, contentDescription = "Buscar")
            }
            PageHeader(title = "María Fernanda", icon = Icons.Outlined.Person, iconHue = colors.slate)
            PageHeader(title = "Cuentas")
        }
    }
}

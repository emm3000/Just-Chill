package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val LabelTextWidth: Dp = 96.dp

@Composable
fun PropertyRow(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    action: LabeledAction? = null,
    column: Dp = LocalEmmSpacing.current.s4,
    value: @Composable () -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val target: Modifier = if (action != null) {
        Modifier
            .pressableRow(onClickLabel = action.label, onClick = action.onClick)
            .heightIn(min = spacing.s12)
    } else {
        Modifier
            .semantics(mergeDescendants = true) {}
            .heightIn(min = spacing.s8)
    }

    PropertyFrame(
        label = { PropertyLabel(icon = icon, label = label) },
        modifier = modifier
            .fillMaxWidth()
            .then(target)
            .padding(horizontal = column, vertical = spacing.s1),
        value = value,
    )
}

@Composable
internal fun PropertyFrame(
    label: @Composable () -> Unit,
    value: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val iconRoom: Dp = spacing.s5 + spacing.s2

    Layout(
        contents = listOf(label, value),
        modifier = modifier,
        measurePolicy = { (labels: List<Measurable>, values: List<Measurable>), constraints ->
            val valueLeft: Int = (iconRoom + LabelTextWidth * fontScale).roundToPx()
            val valueRoom: Int = constraints.maxWidth - valueLeft
            val narrowestValue: Int = values.maxOfOrNull { it.minIntrinsicWidth(Constraints.Infinity) } ?: 0
            val isLabelWiderThanValue: Boolean = valueRoom < valueLeft

            if (isLabelWiderThanValue || narrowestValue > valueRoom) {
                measureStacked(labels + values, constraints)
            } else {
                measureSideBySide(labels, values, constraints, valueLeft)
            }
        },
    )
}

private fun MeasureScope.measureStacked(lines: List<Measurable>, constraints: Constraints): MeasureResult {
    val loose: Constraints = constraints.copy(minWidth = 0, minHeight = 0)
    val placeables: List<Placeable> = lines.map { it.measure(loose) }
    val height: Int = placeables.sumOf(Placeable::height).coerceAtLeast(constraints.minHeight)

    return layout(constraints.maxWidth, height) {
        placeables.fold(0) { top: Int, placeable: Placeable ->
            placeable.placeRelative(0, top)
            top + placeable.height
        }
    }
}

private fun MeasureScope.measureSideBySide(
    labels: List<Measurable>,
    values: List<Measurable>,
    constraints: Constraints,
    valueLeft: Int,
): MeasureResult {
    val loose: Constraints = constraints.copy(minWidth = 0, minHeight = 0)
    val labelPlaceables: List<Placeable> = labels.map { it.measure(loose.copy(maxWidth = valueLeft)) }
    val valuePlaceables: List<Placeable> = values.map {
        it.measure(loose.copy(maxWidth = constraints.maxWidth - valueLeft))
    }
    val height: Int = (labelPlaceables + valuePlaceables)
        .maxOf(Placeable::height)
        .coerceAtLeast(constraints.minHeight)

    return layout(constraints.maxWidth, height) {
        labelPlaceables.forEach { it.placeRelative(0, (height - it.height) / 2) }
        valuePlaceables.forEach { it.placeRelative(valueLeft, (height - it.height) / 2) }
    }
}

@Composable
internal fun PropertyLabel(icon: ImageVector, label: String, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s2),
        modifier = modifier,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(spacing.s5),
        )
        Text(text = label, style = LocalEmmType.current.bodyM, color = colors.textSecondary)
    }
}

@PreviewAtom
@Composable
private fun PropertyRowPreview() {
    EmmTheme {
        val colors: EmmColors = LocalEmmColors.current
        Column(modifier = Modifier.background(colors.bg)) {
            PropertyRow(icon = Icons.Outlined.DragHandle, label = "Neto") {
                PropertyValue(text = "+S/\u00A01,234,567.00", tone = AmountTone.Pos)
            }
            PropertyRow(
                icon = Icons.Outlined.Sell,
                label = "Categoría",
                action = LabeledAction(label = "Cambiar categoría", onClick = {}),
            ) {
                CategoryTag(name = "Comida", hue = colors.terracotta)
            }
            PropertyRow(
                icon = Icons.Outlined.CalendarToday,
                label = "Fecha",
                action = LabeledAction(label = "Cambiar fecha", onClick = {}),
            ) {
                PropertyValue(text = "Hoy, 25 de diciembre")
            }
        }
    }
}

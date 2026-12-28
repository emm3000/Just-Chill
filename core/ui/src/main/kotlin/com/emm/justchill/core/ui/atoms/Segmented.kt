package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.preview.PreviewRedmi15CWidth
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmRadii
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun <T> Segmented(
    options: List<SegmentOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    spokenLabel: String? = null,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val shape: Shape = LocalEmmRadii.current.rM

    Layout(
        measurePolicy = SegmentsMeasurePolicy(minCellHeight = spacing.s12),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(width = spacing.hairline, color = colors.border, shape = shape)
            .padding(horizontal = CONCENTRIC_CELL_INSET)
            .selectableGroup(),
        content = {
            options.forEach { option ->
                val isSelected: Boolean = option.value == selected
                SegmentCell(
                    label = option.label,
                    spokenLabel = spokenLabel,
                    isSelected = isSelected,
                    onClick = { onSelect(option.value) },
                )
            }
        },
    )
}

private data class SegmentsMeasurePolicy(private val minCellHeight: Dp) : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val width: Int = constraints.maxWidth
        val cellHeight: Int = minCellHeight.roundToPx()

        return if (widthOnOneLine(measurables) <= width) {
            measureOnOneLine(measurables, width, cellHeight)
        } else {
            measureStacked(measurables, width, cellHeight)
        }
    }

    private fun MeasureScope.measureOnOneLine(cells: List<Measurable>, width: Int, minHeight: Int): MeasureResult {
        val edges: List<Int> = (0..cells.size).map { edge: Int -> width * edge / cells.size }
        val height: Int = cells.maxOf { it.maxIntrinsicHeight(width / cells.size) }.coerceAtLeast(minHeight)
        val placeables: List<Placeable> = cells.mapIndexed { index: Int, cell: Measurable ->
            cell.measure(Constraints.fixed(edges[index + 1] - edges[index], height))
        }

        return layout(width, height) {
            placeables.forEachIndexed { index: Int, cell: Placeable -> cell.placeRelative(edges[index], 0) }
        }
    }

    private fun MeasureScope.measureStacked(cells: List<Measurable>, width: Int, minHeight: Int): MeasureResult {
        val room: Constraints = Constraints(minWidth = width, maxWidth = width, minHeight = minHeight)
        val placeables: List<Placeable> = cells.map { it.measure(room) }

        return layout(width, placeables.sumOf(Placeable::height)) {
            var top: Int = 0
            placeables.forEach { cell: Placeable ->
                cell.placeRelative(0, top)
                top += cell.height
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        widthOnOneLine(measurables)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        widthOnOneLine(measurables)

    private fun widthOnOneLine(cells: List<IntrinsicMeasurable>): Int =
        cells.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) } * cells.size
}

data class SegmentOption<T>(val value: T, val label: String)

@Composable
private fun SegmentCell(
    label: String,
    spokenLabel: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val radii: EmmRadii = LocalEmmRadii.current
    val cellShape: Shape = radii.rS

    val bg: Color = if (isSelected) colors.surface2 else Color.Transparent
    val textColor: Color = if (isSelected) colors.textPrimary else colors.textSecondary

    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .selectable(
                selected = isSelected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { if (spokenLabel != null) contentDescription = "$spokenLabel: $label" }
            .padding(vertical = CONCENTRIC_CELL_INSET),
        propagateMinConstraints = true,
    ) {
        Box(
            modifier = Modifier
                .clip(cellShape)
                .background(bg)
                .padding(horizontal = spacing.s3),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = type.labelL,
                color = textColor,
                modifier = Modifier.semantics { if (spokenLabel != null) hideFromAccessibility() },
            )
        }
    }
}

private val CONCENTRIC_CELL_INSET: Dp = 3.dp

@PreviewAtom
@PreviewRedmi15CWidth
@Composable
private fun SegmentedPreview() {
    EmmTheme {
        val colors: EmmColors = LocalEmmColors.current
        val spacing: EmmSpacing = LocalEmmSpacing.current
        Column(modifier = Modifier.background(colors.bg).padding(spacing.s4)) {
            Segmented(
                options = listOf(
                    SegmentOption(value = "expense", label = "Gasto"),
                    SegmentOption(value = "income", label = "Ingreso"),
                ),
                selected = "expense",
                onSelect = {},
            )
        }
    }
}

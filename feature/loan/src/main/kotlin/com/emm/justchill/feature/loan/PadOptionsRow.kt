package com.emm.justchill.feature.loan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.core.ui.chips.ChipTextMeasurer
import com.emm.justchill.core.ui.chips.rememberChipTextMeasurer
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun PadOptionsRow(options: List<PadOption>, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val fit: PadOptionsFit = rememberOptionsFit(rowWidth = constraints.maxWidth, options = options)

        Row(horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2)) {
            options.forEachIndexed { index: Int, option: PadOption ->
                OptionChip(
                    option = option,
                    width = fit.widths[index],
                    hasDrawing = fit.hasDrawings,
                    linesOfLabel = if (option.isNote) 1 else fit.linesOfLabel,
                )
            }
        }
    }
}

@Composable
private fun rememberOptionsFit(rowWidth: Int, options: List<PadOption>): PadOptionsFit {
    val text: ChipTextMeasurer = rememberChipTextMeasurer()
    val drawingSize: Dp = LocalEmmSpacing.current.s5
    val gap: Int = with(LocalDensity.current) { LocalEmmSpacing.current.s2.roundToPx() }

    val drawn = PadOptionsFit(options.map { text.widthOf(it.label, drawingSize) }, hasDrawings = true)
    val plain = PadOptionsFit(options.map { text.widthOf(it.label, drawingSize = null) }, hasDrawings = false)
    val folded = PadOptionsFit(
        widths = options.map { text.widthOfTheWidestWord(it.label) },
        hasDrawings = false,
        linesOfLabel = 2,
    )
    return PadOptionsRoom(
        room = rowWidth - gap * (options.size - 1),
        noteIndex = options.indexOfFirst(PadOption::isNote),
        shortestNote = text.widthOf(EMPTY_NOTE, drawingSize = null),
    ).fit(drawn, plain, folded)
}

@Composable
private fun OptionChip(option: PadOption, width: Int, hasDrawing: Boolean, linesOfLabel: Int) {
    EmmChip(
        label = option.label,
        onClick = option.onClick,
        spokenLabel = option.spokenLabel,
        spokenAction = option.spokenAction,
        maxLines = linesOfLabel,
        modifier = Modifier.widthIn(max = with(LocalDensity.current) { width.toDp() }),
        leading = if (hasDrawing) ({ OptionIcon(option.icon) }) else null,
    )
}

@Composable
private fun OptionIcon(icon: ImageVector) {
    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(LocalEmmSpacing.current.s5))
}

@PreviewAtom
@Composable
private fun PadOptionsRowPreview() {
    EmmTheme {
        PadOptionsRow(options = listOf(dayOption("Hoy", onClick = {}), noteOption("Entradas", onClick = {})))
    }
}

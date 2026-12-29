package com.emm.justchill.feature.transaction.categorychips

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.chips.CHIP_COLUMNS
import com.emm.justchill.core.ui.chips.ChipGridFit
import com.emm.justchill.core.ui.chips.ChipTextMeasurer
import com.emm.justchill.core.ui.chips.gridOf
import com.emm.justchill.core.ui.chips.rememberChipTextMeasurer
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun BoxWithConstraintsScope.rememberFitOf(
    categories: List<SelectableCategory>,
): ChipGridFit<SelectableCategory> {
    val text: ChipTextMeasurer = rememberChipTextMeasurer()
    val drawingSize: Dp = chipDrawingSize
    val gap: Int = with(LocalDensity.current) { LocalEmmSpacing.current.s2.roundToPx() }
    val chipWidth: Int = (constraints.maxWidth - gap) / CHIP_COLUMNS

    return remember(categories, text, chipWidth) {
        text.gridOf(categories, SelectableCategory::name, MORE_LABEL, chipWidth, drawingSize)
    }
}

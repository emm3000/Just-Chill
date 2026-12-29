package com.emm.justchill.feature.transaction.categorychips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.ChipTone
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.category.resolvedIcon
import com.emm.justchill.core.ui.chips.CHIP_COLUMNS
import com.emm.justchill.core.ui.chips.ChipGridFit
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.capture.populatedCaptureState

internal const val MORE_LABEL: String = "Más"

internal val chipDrawingSize: Dp
    @Composable get() = LocalEmmSpacing.current.s6

@Composable
internal fun ColumnScope.CategoryChipRows(
    fit: ChipGridFit<SelectableCategory>,
    press: CategoryChipPress,
    onPick: (SelectableCategory) -> Unit,
    lastChip: (@Composable (Modifier) -> Unit)?,
) {
    val rowHeight: Dp = with(LocalDensity.current) { fit.rowHeight.toDp() }
    val cells: List<SelectableCategory?> = if (lastChip == null) fit.chips else fit.chips + null

    cells.chunked(CHIP_COLUMNS).forEach { row: List<SelectableCategory?> ->
        Row(horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2)) {
            row.forEach { category: SelectableCategory? ->
                val cell: Modifier = Modifier.weight(1f).heightIn(min = rowHeight)
                if (category == null) {
                    lastChip?.invoke(cell)
                } else {
                    CategoryChip(category, press, fit.hasDrawings, onClick = { onPick(category) }, cell)
                }
            }
            if (row.size < CHIP_COLUMNS) Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun CategoryChip(
    category: SelectableCategory,
    press: CategoryChipPress,
    hasDrawing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isMuted: Boolean = press == CategoryChipPress.Save(Money.Zero)
    val isSelected: Boolean? = (press as? CategoryChipPress.Choose)?.let { it.chosen == category.categoryId }
    val hasOwnInk: Boolean = !isMuted && isSelected != true

    EmmChip(
        label = category.name,
        onClick = onClick,
        modifier = modifier,
        tone = if (isMuted) ChipTone.Muted else ChipTone.Filled,
        isSelected = isSelected,
        spokenLabel = press.spokenLabel(category),
        leading = if (hasDrawing) ({ CategoryDrawing(category, hasOwnInk = hasOwnInk) }) else null,
    )
}

private fun CategoryChipPress.spokenLabel(category: SelectableCategory): String? = when (this) {
    is CategoryChipPress.Choose -> null

    is CategoryChipPress.Save ->
        if (amount == Money.Zero) null else "Guardar ${amount.balanceFormatted()} en ${category.name}"
}

@Composable
private fun CategoryDrawing(category: SelectableCategory, hasOwnInk: Boolean) {
    val ink: Color =
        if (hasOwnInk) LocalEmmColors.current.resolvedHue(category.colorId).ink else LocalContentColor.current

    Icon(
        imageVector = category.resolvedIcon,
        contentDescription = null,
        tint = ink,
        modifier = Modifier.size(chipDrawingSize),
    )
}

@PreviewAtom
@Composable
private fun CategoryChipRowsPreview() {
    EmmTheme {
        Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2)) {
            CategoryChipRows(
                fit = ChipGridFit(populatedCaptureState().categories, rowHeight = 0, hasDrawings = true),
                press = CategoryChipPress.Save(populatedCaptureState().typed.money),
                onPick = {},
                lastChip = null,
            )
        }
    }
}

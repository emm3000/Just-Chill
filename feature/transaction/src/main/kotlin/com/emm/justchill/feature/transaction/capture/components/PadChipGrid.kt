package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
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
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.capture.populatedCaptureState
import com.emm.justchill.feature.transaction.scrollThumb

internal const val MORE_LABEL: String = "Más"

internal val chipDrawingSize: Dp
    @Composable get() = LocalEmmSpacing.current.s6

@Composable
internal fun PadChipGrid(
    fit: ChipGridFit,
    rowGap: Dp,
    amount: Money,
    onPick: (SelectableCategory) -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll: ScrollState = rememberScrollState()
    val rowHeight: Dp = with(LocalDensity.current) { fit.rowHeight.toDp() }
    val cells: List<SelectableCategory?> = fit.categories + null

    Column(
        verticalArrangement = Arrangement.spacedBy(rowGap),
        modifier = modifier.scrollThumb(scroll).verticalScroll(scroll),
    ) {
        cells.chunked(CHIP_COLUMNS).forEach { row: List<SelectableCategory?> ->
            Row(horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2)) {
                row.forEach { category: SelectableCategory? ->
                    val cell: Modifier = Modifier.weight(1f).heightIn(min = rowHeight)
                    if (category == null) {
                        MoreChip(onClick = onMore, modifier = cell)
                    } else {
                        CategoryChip(category, amount, fit.hasDrawings, onClick = { onPick(category) }, cell)
                    }
                }
                if (row.size < CHIP_COLUMNS) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CategoryChip(
    category: SelectableCategory,
    amount: Money,
    hasDrawing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasAmount: Boolean = amount != Money.Zero

    EmmChip(
        label = category.name,
        onClick = onClick,
        modifier = modifier,
        tone = if (hasAmount) ChipTone.Filled else ChipTone.Muted,
        spokenLabel = if (hasAmount) "Guardar ${amount.balanceFormatted()} en ${category.name}" else null,
        leading = if (hasDrawing) ({ CategoryDrawing(category, isColored = hasAmount) }) else null,
    )
}

@Composable
private fun CategoryDrawing(category: SelectableCategory, isColored: Boolean) {
    val ink: Color =
        if (isColored) LocalEmmColors.current.resolvedHue(category.colorId).ink else LocalContentColor.current

    Icon(
        imageVector = category.resolvedIcon,
        contentDescription = null,
        tint = ink,
        modifier = Modifier.size(chipDrawingSize),
    )
}

@Composable
private fun MoreChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    EmmChip(
        label = MORE_LABEL,
        onClick = onClick,
        modifier = modifier,
        tone = ChipTone.Outlined,
        spokenLabel = "Más categorías",
        leading = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = LocalEmmColors.current.textSecondary,
                modifier = Modifier.size(chipDrawingSize),
            )
        },
    )
}

@PreviewAtom
@Composable
private fun PadChipGridPreview() {
    EmmTheme {
        PadChipGrid(
            fit = ChipGridFit(populatedCaptureState().categories, rowHeight = 0, hasDrawings = true),
            rowGap = LocalEmmSpacing.current.s2,
            amount = populatedCaptureState().typed.money,
            onPick = {},
            onMore = {},
        )
    }
}

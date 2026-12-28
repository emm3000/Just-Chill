package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.atoms.ChipTone
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.capture.populatedCaptureState
import com.emm.justchill.feature.transaction.categorychips.CategoryChipPress
import com.emm.justchill.feature.transaction.categorychips.CategoryChipRows
import com.emm.justchill.feature.transaction.categorychips.ChipGridFit
import com.emm.justchill.feature.transaction.categorychips.MORE_LABEL
import com.emm.justchill.feature.transaction.categorychips.chipDrawingSize
import com.emm.justchill.feature.transaction.scrollThumb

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

    Column(
        verticalArrangement = Arrangement.spacedBy(rowGap),
        modifier = modifier.scrollThumb(scroll).verticalScroll(scroll),
    ) {
        CategoryChipRows(
            fit = fit,
            press = CategoryChipPress.Save(amount),
            onPick = onPick,
            lastChip = { cell: Modifier -> MoreChip(onClick = onMore, modifier = cell) },
        )
    }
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

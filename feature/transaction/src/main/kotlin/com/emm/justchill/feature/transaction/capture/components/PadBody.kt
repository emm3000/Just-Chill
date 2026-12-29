package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.atoms.Keypad
import com.emm.justchill.core.ui.atoms.ShortestKeypadHeight
import com.emm.justchill.core.ui.atoms.TypedAmountLine
import com.emm.justchill.core.ui.navigation.rememberTapsWhenResumed
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.capture.AddTransactionIntent
import com.emm.justchill.feature.transaction.capture.AddTransactionSheet
import com.emm.justchill.feature.transaction.capture.AddTransactionUiState
import com.emm.justchill.feature.transaction.capture.PadCatalog
import com.emm.justchill.feature.transaction.capture.populatedCaptureState
import com.emm.justchill.feature.transaction.categorychips.CHIP_COLUMNS
import com.emm.justchill.feature.transaction.categorychips.ChipTextRoom
import com.emm.justchill.feature.transaction.categorychips.chipDrawingSize
import com.emm.justchill.feature.transaction.categorychips.gridOf
import com.emm.justchill.feature.transaction.categorychips.rememberChipTextRoom

private const val MOST_ROWS: Int = 5
private const val FEWEST_ROWS: Int = 3

@Composable
internal fun PadBody(
    state: AddTransactionUiState,
    onIntent: (AddTransactionIntent) -> Unit,
    onAddNewAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val density: Density = LocalDensity.current
    val onTapWhenResumed: (AddTransactionIntent.OnSheetRequested) -> Unit = rememberTapsWhenResumed(onIntent)
    val canOpenAPage: Boolean = state.accountSelected == null
    val onSheetTap: (AddTransactionIntent.OnSheetRequested) -> Unit = if (canOpenAPage) onTapWhenResumed else onIntent
    val isLoaded: Boolean = state.catalog is PadCatalog.Loaded

    BoxWithConstraints(modifier = modifier.padding(horizontal = spacing.s5)) {
        val fit: PadFit = padFit(state)
        val gap: Dp = with(density) { fit.gap.toDp() }

        Column(modifier = Modifier.fillMaxSize()) {
            TypedAmountLine(
                typed = state.typed,
                modifier = Modifier
                    .padding(top = spacing.s1)
                    .heightIn(max = with(density) { fit.tallestAmount.toDp() }),
            )
            Spacer(modifier = Modifier.height(gap))
            if (isLoaded) {
                PadDetailsRow(
                    state = state,
                    onRequestSheet = { sheet -> onSheetTap(AddTransactionIntent.OnSheetRequested(sheet)) },
                    onAddNewAccount = onAddNewAccount,
                )
            }
            Spacer(modifier = Modifier.height(spacing.s3))
            Spacer(modifier = Modifier.weight(1f))
            if (isLoaded) {
                PadPromptLine(state.prompt, state.transactionType, state.attemptCount)
                PadChipGrid(
                    fit = fit.grid,
                    rowGap = gap,
                    amount = state.typed.money,
                    onPick = { category -> onIntent(AddTransactionIntent.OnCategoryPicked(category)) },
                    onMore = { onSheetTap(AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Category)) },
                    modifier = Modifier
                        .padding(top = gap, bottom = spacing.s1)
                        .fillMaxWidth()
                        .height(with(density) { fit.gridHeight.toDp() }),
                )
            }
            Keypad(
                onKey = { key -> onIntent(AddTransactionIntent.OnKeyPressed(key)) },
                isEnabled = !state.isSaving,
            )
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.padFit(state: AddTransactionUiState): PadFit {
    val text: ChipTextRoom = rememberChipTextRoom()
    val drawingSize: Dp = chipDrawingSize
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val promptHeight: Dp = padPromptHeight()
    val density: Density = LocalDensity.current

    return remember(state.catalog, state.transactionType, constraints, text, promptHeight) {
        with(density) {
            val chipWidth: Int = (constraints.maxWidth - spacing.s2.roundToPx()) / CHIP_COLUMNS
            val detailsHeight: Int = text.heightOf(state.dateLabel, constraints.maxWidth, drawingSize = null)
            val gaps: Int = spacing.s1.roundToPx() * 2 + spacing.s3.roundToPx()
            val fixedHeight: Int =
                gaps + detailsHeight + promptHeight.roundToPx() + ShortestKeypadHeight.roundToPx()

            PadRoom(
                spareHeight = constraints.maxHeight - fixedHeight,
                shortestAmount = spacing.s10.roundToPx(),
                tightGap = spacing.s1.roundToPx(),
                looseGap = spacing.s2.roundToPx(),
            ).fit(
                (MOST_ROWS downTo FEWEST_ROWS).map { rows: Int ->
                    text.gridOf(state.chips(rows * CHIP_COLUMNS - 1), chipWidth, drawingSize)
                },
            )
        }
    }
}

@PreviewAtom
@Composable
private fun PadBodyPreview() {
    EmmTheme {
        PadBody(state = populatedCaptureState(), onIntent = {}, onAddNewAccount = {})
    }
}

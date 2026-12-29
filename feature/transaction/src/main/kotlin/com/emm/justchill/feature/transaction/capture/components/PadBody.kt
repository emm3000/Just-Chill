package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.atoms.Keypad
import com.emm.justchill.core.ui.atoms.TypedAmountLine
import com.emm.justchill.core.ui.pad.PadFit
import com.emm.justchill.core.ui.pad.rememberPadFit
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.capture.AddTransactionIntent
import com.emm.justchill.feature.transaction.capture.AddTransactionSheet
import com.emm.justchill.feature.transaction.capture.AddTransactionUiState
import com.emm.justchill.feature.transaction.capture.PadCatalog
import com.emm.justchill.feature.transaction.capture.populatedCaptureState
import com.emm.justchill.feature.transaction.categorychips.MORE_LABEL
import com.emm.justchill.feature.transaction.categorychips.chipDrawingSize

@Composable
internal fun PadBody(
    state: AddTransactionUiState,
    onIntent: (AddTransactionIntent) -> Unit,
    onAddNewAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val density: Density = LocalDensity.current
    val openCategories: () -> Unit = {
        onIntent(AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Category))
    }
    val isLoaded: Boolean = state.catalog is PadCatalog.Loaded

    BoxWithConstraints(modifier = modifier.padding(horizontal = spacing.s5)) {
        val fit: PadFit<SelectableCategory> = rememberPadFit(
            chipsFor = state::chips,
            nameOf = SelectableCategory::name,
            lastLabel = MORE_LABEL,
            drawingSize = chipDrawingSize,
            dateLabel = state.dateLabel,
            promptAndNoticeHeight = with(density) { padPromptHeight().roundToPx() },
        )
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
                    onRequestSheet = { sheet -> onIntent(AddTransactionIntent.OnSheetRequested(sheet)) },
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
                    // Guarded only while "Crear cuenta", which opens a page, is beside it: see PadDetailsRow.
                    onMore = if (state.accountSelected ==
                        null
                    ) {
                        dropUnlessResumed { openCategories() }
                    } else {
                        openCategories
                    },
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

@PreviewAtom
@Composable
private fun PadBodyPreview() {
    EmmTheme {
        PadBody(state = populatedCaptureState(), onIntent = {}, onAddNewAccount = {})
    }
}
